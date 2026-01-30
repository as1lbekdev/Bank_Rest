package com.example.bankcards.service;



import com.example.bankcards.dto.BankCardDTO;
import com.example.bankcards.dto.CreateCardRequest;
import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.*;
import com.example.bankcards.repository.BankCardRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.util.EncryptionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BankCardService {

    private final BankCardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionUtil encryptionUtil;

    @Transactional
    public BankCardDTO createCard(CreateCardRequest request) {
        log.info("Creating card for user: {}", request.getOwnerId());

        // Check if user exists
        User owner = userRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new UserNotFoundException(request.getOwnerId()));

        // Encrypt card number and check for duplicates
        String encryptedCardNumber = encryptionUtil.encrypt(request.getCardNumber());
        if (cardRepository.existsByCardNumber(encryptedCardNumber)) {
            throw new DuplicateResourceException("Card with this number already exists");
        }

        // Create card
        BankCard card = BankCard.builder()
                .cardNumber(encryptedCardNumber)
                .maskedCardNumber(encryptionUtil.maskCardNumber(request.getCardNumber()))
                .cardHolderName(request.getCardHolderName())
                .expiryDate(request.getExpiryDate())
                .cardType(request.getCardType())
                .cvv(encryptionUtil.encrypt(request.getCvv()))
                .balance(request.getInitialBalance())
                .status(CardStatus.ACTIVE)
                .owner(owner)
                .build();

        card = cardRepository.save(card);
        log.info("Card created successfully: {}", card.getId());

        return mapToDTO(card);
    }

    @Transactional(readOnly = true)
    public BankCardDTO getCardById(Long cardId, String username) {
        BankCard card = cardRepository.findByIdWithOwner(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        // Check authorization
        if (!card.getOwner().getUsername().equals(username) && !isAdmin(username)) {
            throw new UnauthorizedAccessException("You don't have permission to access this card");
        }

        return mapToDTO(card);
    }

    @Transactional(readOnly = true)
    public Page<BankCardDTO> getUserCards(Long userId, CardStatus status, Pageable pageable) {
        Page<BankCard> cards;
        if (status != null) {
            cards = cardRepository.findByOwnerIdAndStatus(userId, status, pageable);
        } else {
            cards = cardRepository.findByOwnerId(userId, pageable);
        }
        return cards.map(this::mapToDTO);
    }

    @Transactional(readOnly = true)
    public Page<BankCardDTO> getAllCards(CardStatus status, Pageable pageable) {
        Page<BankCard> cards;
        if (status != null) {
            cards = cardRepository.findByStatus(status, pageable);
        } else {
            cards = cardRepository.findAll(pageable);
        }
        return cards.map(this::mapToDTO);
    }

    @Transactional
    public BankCardDTO blockCard(Long cardId, String reason, String username) {
        BankCard card = cardRepository.findByIdWithOwner(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        // Check authorization
        if (!card.getOwner().getUsername().equals(username) && !isAdmin(username)) {
            throw new UnauthorizedAccessException("You don't have permission to block this card");
        }

        card.block(reason);
        card = cardRepository.save(card);
        log.info("Card blocked: {}, reason: {}", cardId, reason);

        return mapToDTO(card);
    }

    @Transactional
    public BankCardDTO activateCard(Long cardId) {
        BankCard card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        card.activate();
        card = cardRepository.save(card);
        log.info("Card activated: {}", cardId);

        return mapToDTO(card);
    }

    @Transactional
    public void deleteCard(Long cardId) {
        if (!cardRepository.existsById(cardId)) {
            throw new CardNotFoundException(cardId);
        }
        cardRepository.deleteById(cardId);
        log.info("Card deleted: {}", cardId);
    }

    @Transactional(readOnly = true)
    public List<BankCardDTO> getMyCards(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + username));

        List<BankCard> cards = cardRepository.findAllByOwnerId(user.getId());
        return cards.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private boolean isAdmin(String username) {
        User user = userRepository.findByUsernameWithRoles(username)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + username));
        return user.getRoles().stream()
                .anyMatch(role -> role.name().equals("ADMIN"));
    }

    private BankCardDTO mapToDTO(BankCard card) {
        return BankCardDTO.builder()
                .id(card.getId())
                .maskedCardNumber(card.getMaskedCardNumber())
                .cardHolderName(card.getCardHolderName())
                .expiryDate(card.getExpiryDate())
                .status(card.getStatus())
                .balance(card.getBalance())
                .cardType(card.getCardType())
                .ownerUsername(card.getOwner().getUsername())
                .ownerId(card.getOwner().getId())
                .createdAt(card.getCreatedAt())
                .updatedAt(card.getUpdatedAt())
                .blockedReason(card.getBlockedReason())
                .blockedAt(card.getBlockedAt())
                .build();
    }
}