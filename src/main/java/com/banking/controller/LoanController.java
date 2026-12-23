package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.*;
import com.banking.exception.AccountException;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.*;
import java.util.*;

/** Demo loans: KES 500 to 50,000 with a flat 10% charge. Staff approve. */
@RestController
@RequiredArgsConstructor
@Transactional
public class LoanController {
    private final LoanRepository loans;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    @GetMapping("/api/loans")
    public ApiResponse<List<Loan>> mine(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(loans.findByOwner(me.getUsername()), "OK");
    }

    @PostMapping("/api/loans")
    public ApiResponse<Loan> apply(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        String number = body.getOrDefault("accountNumber", "");
        if (!accounts.existsByAccountNumberAndUserUsername(number, me.getUsername()))
            throw new AccountException("Account not found");
        // locking the account stops two applications being accepted at once
        Account a = accounts.findByAccountNumberForUpdate(number).orElseThrow();
        if (!"KES".equals(a.getCurrency())) throw new AccountException("Choose a KES account");
        BigDecimal amount = money(body.get("amount"));
        if (amount.compareTo(new BigDecimal("500")) < 0 || amount.compareTo(new BigDecimal("50000")) > 0)
            throw new AccountException("Borrow between KES 500 and 50000");
        if (loans.existsByOwnerAndStatusIn(me.getUsername(), List.of("PENDING", "ACTIVE")))
            throw new AccountException("You already have a loan or application");
        Loan loan = new Loan();
        loan.setOwner(me.getUsername());
        loan.setAccountNumber(number);
        loan.setAmount(amount);
        loan.setOutstanding(amount.multiply(new BigDecimal("1.10")).setScale(2, RoundingMode.HALF_UP));
        return ApiResponse.success(loans.save(loan), "Application sent");
    }

    @PostMapping("/api/transactions/loan-repay")
    public ApiResponse<Loan> repay(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        Loan loan = loans.findWithLockById(Long.valueOf(body.getOrDefault("loanId", "0")))
            .filter(l -> l.getOwner().equals(me.getUsername()) && "ACTIVE".equals(l.getStatus()))
            .orElseThrow(() -> new AccountException("Loan not found"));
        BigDecimal amount = money(body.get("amount"));
        Account a = accounts.findByAccountNumberForUpdate(loan.getAccountNumber()).orElseThrow();
        if (a.getStatus() != Account.AccountStatus.ACTIVE) throw new AccountException("Account is not active");
        if (amount.signum() == 0 || amount.compareTo(loan.getOutstanding()) > 0
                || amount.compareTo(a.getAvailableBalance()) > 0)
            throw new AccountException("Check the amount and your balance");
        post(a, amount.negate(), Transaction.TransactionType.PAYMENT, "Loan repayment");
        loan.setOutstanding(loan.getOutstanding().subtract(amount));
        if (loan.getOutstanding().signum() == 0) loan.setStatus("PAID");
        return ApiResponse.success(loan, "Repayment received");
    }

    @GetMapping("/api/bank/loans")
    public ApiResponse<List<Loan>> all() {
        return ApiResponse.success(loans.findAll(), "OK");
    }

    @PutMapping("/api/bank/loans/{id}")
    public ApiResponse<Loan> decide(@PathVariable Long id, @RequestParam boolean approve) {
        Loan loan = loans.findWithLockById(id).filter(l -> "PENDING".equals(l.getStatus()))
            .orElseThrow(() -> new AccountException("No pending loan"));
        if (approve) {
            Account a = accounts.findByAccountNumberForUpdate(loan.getAccountNumber()).orElseThrow();
            if (a.getStatus() != Account.AccountStatus.ACTIVE) throw new AccountException("Account is not active");
            post(a, loan.getAmount(), Transaction.TransactionType.DEPOSIT, "Loan disbursement");
        }
        loan.setStatus(approve ? "ACTIVE" : "REJECTED");
        return ApiResponse.success(loan, "Done");
    }

    private void post(Account a, BigDecimal amount, Transaction.TransactionType type, String description) {
        a.setBalance(a.getBalance().add(amount));
        a.setAvailableBalance(a.getAvailableBalance().add(amount));
        transactions.save(Transaction.builder()
            .transactionReference("TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 15).toUpperCase())
            .account(a).transactionType(type).status(Transaction.TransactionStatus.COMPLETED)
            .amount(amount).balanceAfter(a.getBalance()).description(description).build());
    }

    private BigDecimal money(String text) {
        if (text == null || !text.matches("\\d{1,7}(\\.\\d{1,2})?")) throw new AccountException("Invalid amount");
        return new BigDecimal(text);
    }
}
