package com.example.bankcards.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bank_cards", indexes = {
        @Index(name = "idx_card_number", columnList = "card_number"),
        @Index(name = "idx_owner_id", columnList = "owner_id"),
        @Index(name = "idx_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BankCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "card_number", nullable = false, unique = true, length = 500)
    private String cardNumber; // Encrypted card number

    @Column(name = "masked_card_number", nullable = false, length = 19)
    private String maskedCardNumber; // Format: **** **** **** 1234

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "card_holder_name", nullable = false, length = 100)
    private String cardHolderName;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private CardStatus status = CardStatus.ACTIVE;

    @Column(nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal balance = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "card_type", nullable = false, length = 20)
    @Builder.Default
    private CardType cardType = CardType.DEBIT;

    @Column(name = "cvv", nullable = false, length = 500)
    private String cvv; // Encrypted CVV

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "blocked_reason", length = 500)
    private String blockedReason;

    @Column(name = "blocked_at")
    private LocalDateTime blockedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        updateStatus();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        updateStatus();
    }

    private void updateStatus() {
        if (expiryDate != null && expiryDate.isBefore(LocalDate.now()) && status == CardStatus.ACTIVE) {
            status = CardStatus.EXPIRED;
        }
    }

    public boolean isActive() {
        return status == CardStatus.ACTIVE;
    }

    public boolean canPerformTransaction() {
        return status == CardStatus.ACTIVE && !expiryDate.isBefore(LocalDate.now());
    }

    public void block(String reason) {
        this.status = CardStatus.BLOCKED;
        this.blockedReason = reason;
        this.blockedAt = LocalDateTime.now();
    }

    public void activate() {
        if (expiryDate.isBefore(LocalDate.now())) {
            this.status = CardStatus.EXPIRED;
        } else {
            this.status = CardStatus.ACTIVE;
            this.blockedReason = null;
            this.blockedAt = null;
        }
    }

    public void debit(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (balance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient balance");
        }
        balance = balance.subtract(amount);
    }

    public void credit(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        balance = balance.add(amount);
    }
}