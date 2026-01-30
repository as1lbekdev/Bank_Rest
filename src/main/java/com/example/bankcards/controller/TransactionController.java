package com.example.bankcards.controller;


import com.example.bankcards.dto.TransactionDTO;
import com.example.bankcards.dto.TransferRequest;
import com.example.bankcards.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Transactions", description = "Transaction management APIs")
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/transfer")
    @Operation(summary = "Transfer money between own cards")
    public ResponseEntity<TransactionDTO> transfer(
            @Valid @RequestBody TransferRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.transferBetweenOwnCards(request, authentication.getName()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get transaction by ID")
    public ResponseEntity<TransactionDTO> getTransaction(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(transactionService.getTransactionById(id, authentication.getName()));
    }

    @GetMapping("/card/{cardId}")
    @Operation(summary = "Get card transactions")
    public ResponseEntity<Page<TransactionDTO>> getCardTransactions(
            @PathVariable Long cardId,
            Authentication authentication,
            @PageableDefault(size = 10, sort = "transactionDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(transactionService.getCardTransactions(cardId, authentication.getName(), pageable));
    }

    @GetMapping("/my-transactions")
    @Operation(summary = "Get my transactions")
    public ResponseEntity<Page<TransactionDTO>> getMyTransactions(
            Authentication authentication,
            @PageableDefault(size = 10, sort = "transactionDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(transactionService.getMyTransactions(authentication.getName(), pageable));
    }

    @GetMapping("/reference/{referenceNumber}")
    @Operation(summary = "Get transaction by reference number")
    public ResponseEntity<TransactionDTO> getTransactionByReference(
            @PathVariable String referenceNumber
    ) {
        return ResponseEntity.ok(transactionService.getTransactionByReference(referenceNumber));
    }
}