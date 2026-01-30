package com.example.bankcards.dto;


import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.CardType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankCardDTO {

    private Long id;
    private String maskedCardNumber;
    private String cardHolderName;
    private LocalDate expiryDate;
    private CardStatus status;
    private BigDecimal balance;
    private CardType cardType;
    private String ownerUsername;
    private Long ownerId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String blockedReason;
    private LocalDateTime blockedAt;
}