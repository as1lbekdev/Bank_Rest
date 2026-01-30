package com.example.bankcards.service;



import com.example.bankcards.dto.TransactionDTO;
import com.example.bankcards.dto.TransferRequest;
import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.Transaction;
import com.example.bankcards.entity.TransactionStatus;
import com.example.bankcards.exception.*;
import com.example.bankcards.repository.BankCardRepository;
import com.example.bankcards.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final BankCardRepository cardRepository;

    @Transactional
    public TransactionDTO transferBetweenOwnCards(TransferRequest request, String username) {
        log.info("Processing transfer from card {} to card {} for user: {}",
                request.getFromCardId(), request.getToCardId(), username);


        BankCard fromCard = cardRepository.findByIdWithOwner(request.getFromCardId())
                .orElseThrow(() -> new CardNotFoundException(request.getFromCardId()));

        BankCard toCard = cardRepository.findByIdWithOwner(request.getToCardId())
                .orElseThrow(() -> new CardNotFoundException(request.getToCardId()));


        if (!fromCard.getOwner().getUsername().equals(username) ||
                !toCard.getOwner().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("Both cards must belong to you");
        }


        if (fromCard.getId().equals(toCard.getId())) {
            throw new InvalidCardException("Cannot transfer to the same card");
        }


        if (!fromCard.canPerformTransaction()) {
            throw new CardNotActiveException("Source card is not active or has expired");
        }
        if (!toCard.canPerformTransaction()) {
            throw new CardNotActiveException("Destination card is not active or has expired");
        }


        if (fromCard.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient balance on source card");
        }


        try {
            fromCard.debit(request.getAmount());
            toCard.credit(request.getAmount());

            cardRepository.save(fromCard);
            cardRepository.save(toCard);


            Transaction transaction = Transaction.builder()
                    .fromCard(fromCard)
                    .toCard(toCard)
                    .amount(request.getAmount())
                    .description(request.getDescription())
                    .status(TransactionStatus.COMPLETED)
                    .build();

            transaction = transactionRepository.save(transaction);
            log.info("Transfer completed successfully. Transaction ID: {}", transaction.getId());

            return mapToDTO(transaction);

        } catch (Exception e) {
            log.error("Transfer failed: {}", e.getMessage());
            throw new RuntimeException("Transfer failed: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public TransactionDTO getTransactionById(Long transactionId, String username) {
        Transaction transaction = transactionRepository.findByIdWithCards(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));


        if (!transaction.getFromCard().getOwner().getUsername().equals(username) &&
                !transaction.getToCard().getOwner().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("You don't have permission to view this transaction");
        }

        return mapToDTO(transaction);
    }

    @Transactional(readOnly = true)
    public Page<TransactionDTO> getCardTransactions(Long cardId, String username, Pageable pageable) {
        BankCard card = cardRepository.findByIdWithOwner(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));


        if (!card.getOwner().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("You don't have permission to view this card's transactions");
        }

        return transactionRepository.findByCardId(cardId, pageable)
                .map(this::mapToDTO);
    }

    @Transactional(readOnly = true)
    public Page<TransactionDTO> getMyTransactions(String username, Pageable pageable) {

        return transactionRepository.findByUserId(getUserIdByUsername(username), pageable)
                .map(this::mapToDTO);
    }

    @Transactional(readOnly = true)
    public TransactionDTO getTransactionByReference(String referenceNumber) {
        Transaction transaction = transactionRepository.findByReferenceNumber(referenceNumber)
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found with reference: " + referenceNumber));
        return mapToDTO(transaction);
    }

    private Long getUserIdByUsername(String username) {

        return 0L;
    }

    private TransactionDTO mapToDTO(Transaction transaction) {
        return TransactionDTO.builder()
                .id(transaction.getId())
                .fromCardMasked(transaction.getFromCard().getMaskedCardNumber())
                .toCardMasked(transaction.getToCard().getMaskedCardNumber())
                .amount(transaction.getAmount())
                .status(transaction.getStatus())
                .transactionDate(transaction.getTransactionDate())
                .description(transaction.getDescription())
                .referenceNumber(transaction.getReferenceNumber())
                .build();
    }
}
