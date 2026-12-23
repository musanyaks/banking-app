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
import java.math.BigDecimal;
import java.util.*;

/** One staff member requests, a different one approves. Originals are never edited. */
@RestController
@RequestMapping("/api/bank/reversals")
@RequiredArgsConstructor
@Transactional
public class ReversalController {
    private final ReversalRepository reversals;
    private final TransactionRepository transactions;
    private final AccountRepository accounts;

    @GetMapping
    public ApiResponse<List<Reversal>> list() {
        return ApiResponse.success(reversals.findAll(), "OK");
    }

    @PostMapping
    public ApiResponse<Reversal> request(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        String reference = body.getOrDefault("reference", "").trim();
        String reason = body.getOrDefault("reason", "").trim();
        reversible(reference);
        if (reason.length() < 5 || reason.length() > 200) throw new AccountException("Give a reason (5 to 200 characters)");
        if (reversals.existsByReferenceAndStatusIn(reference, List.of("PENDING", "APPROVED")))
            throw new AccountException("A reversal already exists for this transaction");
        Reversal r = new Reversal();
        r.setReference(reference);
        r.setReason(reason);
        r.setRequestedBy(me.getUsername());
        return ApiResponse.success(reversals.save(r), "Waiting for a second staff member");
    }

    @PutMapping("/{id}")
    public ApiResponse<Reversal> decide(@AuthenticationPrincipal UserDetails me, @PathVariable Long id,
            @RequestParam boolean approve) {
        Reversal r = reversals.findWithLockById(id).filter(x -> "PENDING".equals(x.getStatus()))
            .orElseThrow(() -> new AccountException("No pending request"));
        if (approve) {
            if (r.getRequestedBy().equals(me.getUsername()))
                throw new AccountException("A different staff member must approve");
            Transaction t = reversible(r.getReference());
            BigDecimal amount = t.getAmount().abs();
            String note = "Reversal of " + r.getReference();
            String own = t.getAccount().getAccountNumber();
            switch (t.getTransactionType()) {
                case DEPOSIT -> post(own, amount.negate(), note);
                case WITHDRAWAL -> post(own, amount, note);
                default -> {
                    post(t.getRecipientAccount(), amount.negate(), note); // fails if already spent
                    post(own, amount, note);
                }
            }
        }
        r.setStatus(approve ? "APPROVED" : "REJECTED");
        r.setDecidedBy(me.getUsername());
        return ApiResponse.success(r, "Done");
    }

    private Transaction reversible(String reference) {
        Transaction t = transactions.findByTransactionReference(reference)
            .orElseThrow(() -> new AccountException("Transaction not found"));
        String d = String.valueOf(t.getDescription());
        boolean allowed = switch (t.getTransactionType()) {
            case DEPOSIT, WITHDRAWAL -> !d.startsWith("Loan ") && !d.startsWith("Reversal of ");
            case TRANSFER -> t.getAmount().signum() < 0 && !d.startsWith("Savings goal:");
            default -> false;
        };
        if (!allowed) throw new AccountException("Only deposits, withdrawals and the sending side of transfers");
        return t;
    }

    private void post(String number, BigDecimal amount, String note) {
        Account a = accounts.findByAccountNumberForUpdate(number).orElseThrow();
        if (a.getStatus() != Account.AccountStatus.ACTIVE) throw new AccountException("Account is not active");
        if (a.getAvailableBalance().add(amount).signum() < 0) throw new AccountException("Not enough money to reverse");
        a.setBalance(a.getBalance().add(amount));
        a.setAvailableBalance(a.getAvailableBalance().add(amount));
        transactions.save(Transaction.builder()
            .transactionReference("TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 15).toUpperCase())
            .account(a).status(Transaction.TransactionStatus.COMPLETED)
            .transactionType(amount.signum() > 0 ? Transaction.TransactionType.DEPOSIT : Transaction.TransactionType.WITHDRAWAL)
            .amount(amount).balanceAfter(a.getBalance()).description(note).build());
    }
}
