package com.banking.dto.response;

import com.banking.entity.Account;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AccountResponse {
    private Long id;
    private String accountNumber;
    private Account.AccountType accountType;
    private Account.AccountStatus status;
    private BigDecimal balance;
    private BigDecimal availableBalance;
    private String currency;
    private LocalDateTime createdAt;

    public static AccountResponse fromEntity(Account account) {
        return AccountResponse.builder()
            .id(account.getId())
            .accountNumber(account.getAccountNumber())
            .accountType(account.getAccountType())
            .status(account.getStatus())
            .balance(account.getBalance())
            .availableBalance(account.getAvailableBalance())
            .currency(account.getCurrency())
            .createdAt(account.getCreatedAt())
            .build();
    }
}
