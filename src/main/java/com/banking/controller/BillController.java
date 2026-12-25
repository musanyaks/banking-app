package com.banking.controller;

import com.banking.dto.response.*;
import com.banking.entity.*;
import com.banking.exception.*;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/** SIMULATED billers: money leaves the account but nothing is sent to a real company. */
@RestController
@RequiredArgsConstructor
public class BillController {
    private static final Set<String> BILLERS = Set.of("Airtime", "Electricity", "Water", "Internet", "TV", "Insurance", "Mobile money", "Government", "Education", "Other");
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final KycRepository kyc;

    @PostMapping("/api/transactions/bill")
    @Transactional
    public ApiResponse<TransactionResponse> pay(@AuthenticationPrincipal UserDetails me,
            @RequestBody Map<String, String> body) {
        String number = body.getOrDefault("accountNumber", "");
        String biller = body.getOrDefault("biller", "");
        String reference = body.getOrDefault("reference", "").trim();
        String text = body.getOrDefault("amount", "");
        if (!accounts.existsByAccountNumberAndUserUsername(number, me.getUsername()))
            throw new TransactionException("Account not found");
        if (!BILLERS.contains(biller)) throw new TransactionException("Unknown biller");
        if (!reference.matches("[A-Za-z0-9+-]{3,30}")) throw new TransactionException("Check the meter or phone number");
        if (!text.matches("\\d{1,7}(\\.\\d{1,2})?") || new BigDecimal(text).signum() == 0)
            throw new TransactionException("Invalid amount");
        BigDecimal amount = new BigDecimal(text);

        Account a = accounts.findByAccountNumberForUpdate(number).orElseThrow();
        if (a.getStatus() != Account.AccountStatus.ACTIVE || !"KES".equals(a.getCurrency()))
            throw new TransactionException("Choose an active KES account");
        if (amount.compareTo(a.getAvailableBalance()) > 0) throw new InsufficientFundsException("Insufficient funds");
        BigDecimal sent = transactions.sentSince(a.getUser().getId(), "KES", LocalDate.now().atStartOfDay());
        BigDecimal limit = new BigDecimal(kyc.existsByUsernameAndStatus(me.getUsername(), "VERIFIED") ? "100000" : "20000");
        if (sent.add(amount).compareTo(limit) > 0)
            throw new TransactionException("Daily limit is KES " + limit);

        a.setBalance(a.getBalance().subtract(amount));
        a.setAvailableBalance(a.getAvailableBalance().subtract(amount));
        Transaction t = transactions.save(Transaction.builder()
            .transactionReference("TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 15).toUpperCase())
            .account(a).transactionType(Transaction.TransactionType.PAYMENT)
            .status(Transaction.TransactionStatus.COMPLETED)
            .amount(amount.negate()).balanceAfter(a.getBalance())
            .recipientAccount(reference).recipientName(biller)
            .description(biller + " " + reference + " (simulated)").build());
        return ApiResponse.success(TransactionResponse.fromEntity(t), "Payment successful");
    }
}
