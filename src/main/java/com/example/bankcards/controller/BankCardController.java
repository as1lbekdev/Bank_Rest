package com.example.bankcards.controller;



import com.example.bankcards.dto.BankCardDTO;
import com.example.bankcards.dto.CreateCardRequest;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.service.BankCardService;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Bank Cards", description = "Bank card management APIs")
public class BankCardController {

    private final BankCardService cardService;

    @PostMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Create a new card (Admin only)")
    public ResponseEntity<BankCardDTO> createCard(
            @Valid @RequestBody CreateCardRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cardService.createCard(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get card by ID")
    public ResponseEntity<BankCardDTO> getCard(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(cardService.getCardById(id, authentication.getName()));
    }

    @GetMapping("/my-cards")
    @Operation(summary = "Get my cards")
    public ResponseEntity<List<BankCardDTO>> getMyCards(
            Authentication authentication
    ) {
        return ResponseEntity.ok(cardService.getMyCards(authentication.getName()));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get user's cards")
    public ResponseEntity<Page<BankCardDTO>> getUserCards(
            @PathVariable Long userId,
            @RequestParam(required = false) CardStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(cardService.getUserCards(userId, status, pageable));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Get all cards (Admin only)")
    public ResponseEntity<Page<BankCardDTO>> getAllCards(
            @RequestParam(required = false) CardStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(cardService.getAllCards(status, pageable));
    }

    @PutMapping("/{id}/block")
    @Operation(summary = "Block a card")
    public ResponseEntity<BankCardDTO> blockCard(
            @PathVariable Long id,
            @RequestParam String reason,
            Authentication authentication
    ) {
        return ResponseEntity.ok(cardService.blockCard(id, reason, authentication.getName()));
    }

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Activate a card (Admin only)")
    public ResponseEntity<BankCardDTO> activateCard(@PathVariable Long id) {
        return ResponseEntity.ok(cardService.activateCard(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Delete a card (Admin only)")
    public ResponseEntity<Void> deleteCard(@PathVariable Long id) {
        cardService.deleteCard(id);
        return ResponseEntity.noContent().build();
    }
}