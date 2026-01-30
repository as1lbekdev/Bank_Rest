package com.example.bankcards.dto;


import com.example.bankcards.entity.TransactionStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDTO {

    private Long id;
    private String fromCardMasked;
    private String toCardMasked;
    private BigDecimal amount;
    private TransactionStatus status;
    private LocalDateTime transactionDate;
    private String description;
    private String referenceNumber;
}