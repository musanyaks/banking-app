package com.banking.service;

import com.banking.dto.request.DepositRequest;
import com.banking.dto.request.TransferRequest;
import com.banking.dto.request.WithdrawRequest;
import com.banking.dto.response.TransactionResponse;
import com.banking.entity.Account;
import com.banking.entity.Transaction;
import com.banking.exception.InsufficientFundsException;
import com.banking.exception.TransactionException;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class TransactionService {

    private final com.banking.repository.KycRepository kyc;

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public TransactionResponse deposit(DepositRequest request) {
        Account account = accountRepository.findByAccountNumberForUpdate(request.getAccountNumber())
            .orElseThrow(() -> new TransactionException("Account not found: " + request.getAccountNumber()));

        if (account.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new TransactionException("Account is not active");
        }

        Transaction transaction = Transaction.builder()
            .transactionReference(generateTransactionReference())
            .account(account)
            .transactionType(Transaction.TransactionType.DEPOSIT)
            .status(Transaction.TransactionStatus.COMPLETED)
            .amount(request.getAmount())
            .description(request.getDescription() != null ? request.getDescription() : "Deposit")
            .build();

        account.setBalance(account.getBalance().add(request.getAmount()));
        account.setAvailableBalance(account.getAvailableBalance().add(request.getAmount()));
        transaction.setBalanceAfter(account.getBalance());

        accountRepository.save(account);
        transaction = transactionRepository.save(transaction);

        log.info("Deposit completed: {} -> {}", request.getAccountNumber(), request.getAmount());
        return TransactionResponse.fromEntity(transaction);
    }

    public TransactionResponse withdraw(WithdrawRequest request) {
        Account account = accountRepository.findByAccountNumberForUpdate(request.getAccountNumber())
            .orElseThrow(() -> new TransactionException("Account not found: " + request.getAccountNumber()));

        if (account.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new TransactionException("Account is not active");
        }

        if (account.getAvailableBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        Transaction transaction = Transaction.builder()
            .transactionReference(generateTransactionReference())
            .account(account)
            .transactionType(Transaction.TransactionType.WITHDRAWAL)
            .status(Transaction.TransactionStatus.COMPLETED)
            .amount(request.getAmount())
            .description(request.getDescription() != null ? request.getDescription() : "Withdrawal")
            .build();

        account.setBalance(account.getBalance().subtract(request.getAmount()));
        account.setAvailableBalance(account.getAvailableBalance().subtract(request.getAmount()));
        transaction.setBalanceAfter(account.getBalance());

        accountRepository.save(account);
        transaction = transactionRepository.save(transaction);

        log.info("Withdrawal completed: {} -> {}", request.getAccountNumber(), request.getAmount());
        return TransactionResponse.fromEntity(transaction);
    }

    public TransactionResponse transfer(TransferRequest request) {
        if (request.getFromAccountNumber().equals(request.getToAccountNumber())) {
            throw new TransactionException("Cannot transfer to the same account");
        }

        Account fromAccount = accountRepository.findByAccountNumberForUpdate(request.getFromAccountNumber())
            .orElseThrow(() -> new TransactionException("Source account not found: " + request.getFromAccountNumber()));

        Account toAccount = accountRepository.findByAccountNumberForUpdate(request.getToAccountNumber())
            .orElseThrow(() -> new TransactionException("Destination account not found: " + request.getToAccountNumber()));

        if (fromAccount.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new TransactionException("Source account is not active");
        }

        if (toAccount.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new TransactionException("Destination account is not active");
        }

        if (fromAccount.getAvailableBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        if (!fromAccount.getCurrency().equals(toAccount.getCurrency())) {
            throw new TransactionException("Both accounts must use the same currency");
        }
        // Daily limit per customer and currency, counted from midnight (server time)
        boolean verified = kyc.existsByUsernameAndStatus(fromAccount.getUser().getUsername(), "VERIFIED");
        BigDecimal limit = new BigDecimal(fromAccount.getCurrency().equals("KES")
            ? (verified ? "100000" : "20000") : (verified ? "1000" : "200"));
        BigDecimal sent = transactionRepository.sentSince(fromAccount.getUser().getId(),
            fromAccount.getCurrency(), java.time.LocalDate.now().atStartOfDay());
        if (sent.add(request.getAmount()).compareTo(limit) > 0) {
            throw new TransactionException("Daily transfer limit is " + fromAccount.getCurrency() + " " + limit);
        }

        // Debit from source account
        Transaction debitTransaction = Transaction.builder()
            .transactionReference(generateTransactionReference())
            .account(fromAccount)
            .transactionType(Transaction.TransactionType.TRANSFER)
            .status(Transaction.TransactionStatus.COMPLETED)
            .amount(request.getAmount().negate())
            .description(request.getDescription() != null ? request.getDescription() : "Transfer to " + request.getToAccountNumber())
            .recipientAccount(request.getToAccountNumber())
            .recipientName(request.getRecipientName())
            .build();

        fromAccount.setBalance(fromAccount.getBalance().subtract(request.getAmount()));
        fromAccount.setAvailableBalance(fromAccount.getAvailableBalance().subtract(request.getAmount()));
        debitTransaction.setBalanceAfter(fromAccount.getBalance());

        // Credit to destination account
        Transaction creditTransaction = Transaction.builder()
            .transactionReference(generateTransactionReference())
            .account(toAccount)
            .transactionType(Transaction.TransactionType.TRANSFER)
            .status(Transaction.TransactionStatus.COMPLETED)
            .amount(request.getAmount())
            .description(request.getDescription() != null ? request.getDescription() : "Transfer from " + request.getFromAccountNumber())
            .recipientAccount(request.getFromAccountNumber())
            .recipientName(fromAccount.getUser().getFirstName() + " " + fromAccount.getUser().getLastName())
            .build();

        toAccount.setBalance(toAccount.getBalance().add(request.getAmount()));
        toAccount.setAvailableBalance(toAccount.getAvailableBalance().add(request.getAmount()));
        creditTransaction.setBalanceAfter(toAccount.getBalance());

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);
        transactionRepository.save(debitTransaction);
        creditTransaction = transactionRepository.save(creditTransaction);

        log.info("Transfer completed: {} -> {} : {}", request.getFromAccountNumber(), request.getToAccountNumber(), request.getAmount());
        return TransactionResponse.fromEntity(creditTransaction);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getAccountTransactions(Long accountId, Pageable pageable) {
        return transactionRepository.findByAccountId(accountId, pageable)
            .map(TransactionResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getUserTransactions(Long userId, Pageable pageable) {
        return transactionRepository.findByUserId(userId, pageable)
            .map(TransactionResponse::fromEntity);
    }

    private String generateTransactionReference() {
        return "TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 15).toUpperCase();
    }
}
