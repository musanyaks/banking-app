package com.banking.dto.response;

import com.banking.entity.Transaction;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TransactionResponse {
    private Long id;
    private String transactionReference;
    private String accountNumber;
    private Transaction.TransactionType transactionType;
    private Transaction.TransactionStatus status;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private String description;
    private String recipientAccount;
    private String recipientName;
    private LocalDateTime createdAt;

    public static TransactionResponse fromEntity(Transaction transaction) {
        return TransactionResponse.builder()
            .id(transaction.getId())
            .transactionReference(transaction.getTransactionReference())
            .accountNumber(transaction.getAccount().getAccountNumber())
            .transactionType(transaction.getTransactionType())
            .status(transaction.getStatus())
            .amount(transaction.getAmount())
            .balanceAfter(transaction.getBalanceAfter())
            .description(transaction.getDescription())
            .recipientAccount(transaction.getRecipientAccount())
            .recipientName(transaction.getRecipientName())
            .createdAt(transaction.getCreatedAt())
            .build();
    }
}
