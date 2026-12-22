package com.banking.service;

import com.banking.dto.request.CreateAccountRequest;
import com.banking.dto.response.AccountResponse;
import com.banking.entity.Account;
import com.banking.entity.User;
import com.banking.exception.AccountException;
import com.banking.repository.AccountRepository;
import com.banking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    public AccountResponse createAccount(Long userId, CreateAccountRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new AccountException("User not found with id: " + userId));

        String accountNumber = generateAccountNumber();

        Account account = Account.builder()
            .accountNumber(accountNumber)
            .user(user)
            .accountType(request.getAccountType())
            .balance(request.getInitialDeposit())
            .availableBalance(request.getInitialDeposit())
            .currency(request.getCurrency())
            .status(Account.AccountStatus.ACTIVE)
            .build();

        account = accountRepository.save(account);
        log.info("Account created successfully: {}", accountNumber);

        return AccountResponse.fromEntity(account);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountByNumber(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
            .orElseThrow(() -> new AccountException("Account not found: " + accountNumber));
        return AccountResponse.fromEntity(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getUserAccounts(Long userId) {
        return accountRepository.findByUserId(userId).stream()
            .map(AccountResponse::fromEntity)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Account getAccountEntity(String accountNumber) {
        return accountRepository.findByAccountNumberForUpdate(accountNumber)
            .orElseThrow(() -> new AccountException("Account not found: " + accountNumber));
    }

    public AccountResponse updateAccountStatus(String accountNumber, Account.AccountStatus status) {
        Account account = getAccountEntity(accountNumber);
        account.setStatus(status);
        account = accountRepository.save(account);
        log.info("Account status updated: {} -> {}", accountNumber, status);
        return AccountResponse.fromEntity(account);
    }

    private String generateAccountNumber() {
        return "ACC" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
