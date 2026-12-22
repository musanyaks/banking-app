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

/** Each goal has its own account. Its money cannot be spent until released to the parent account. */
@RestController
@RequestMapping("/api/goals")
@RequiredArgsConstructor
@Transactional
public class GoalController {
    private final SavingsGoalRepository goals;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    @GetMapping
    public ApiResponse<List<SavingsGoal>> list(@AuthenticationPrincipal UserDetails me) {
        var list = goals.findByOwner(me.getUsername());
        list.forEach(g -> g.setSaved(goalAccount(g).getBalance()));
        return ApiResponse.success(list, "OK");
    }

    @PostMapping
    public ApiResponse<SavingsGoal> create(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        String name = body.getOrDefault("name", "").trim();
        String number = body.getOrDefault("accountNumber", "");
        if (name.isEmpty() || name.length() > 100) throw new AccountException("Enter a goal name");
        if (!accounts.existsByAccountNumberAndUserUsername(number, me.getUsername()))
            throw new AccountException("Account not found");
        SavingsGoal g = new SavingsGoal();
        g.setOwner(me.getUsername());
        g.setAccountNumber(number);
        g.setName(name);
        g.setTarget(money(body.get("target")));
        if (g.getTarget().signum() <= 0) throw new AccountException("Target must be above zero");
        goalAccount(g);
        return ApiResponse.success(goals.save(g), "Goal created");
    }

    /** A positive amount saves; a negative amount releases. */
    @PostMapping("/{id}/move")
    public ApiResponse<SavingsGoal> move(@AuthenticationPrincipal UserDetails me, @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        SavingsGoal g = goals.findByIdAndOwner(id, me.getUsername())
            .orElseThrow(() -> new AccountException("Goal not found"));
        BigDecimal amount = money(body.get("amount"));
        Account own = goalAccount(g);
        Account parent = accounts.findByAccountNumberForUpdate(g.getAccountNumber()).orElseThrow();
        if (parent.getStatus() != Account.AccountStatus.ACTIVE || own.getStatus() != Account.AccountStatus.ACTIVE)
            throw new AccountException("Account is not active");
        BigDecimal limit = amount.signum() > 0 ? parent.getAvailableBalance() : own.getBalance();
        if (amount.signum() == 0 || amount.abs().compareTo(limit) > 0) throw new AccountException("Not enough money");

        parent.setAvailableBalance(parent.getAvailableBalance().subtract(amount));
        parent.setBalance(parent.getBalance().subtract(amount));
        own.setBalance(own.getBalance().add(amount));
        own.setAvailableBalance(own.getAvailableBalance().min(own.getBalance())); // saved money stays locked
        record(parent, own, amount.negate(), g.getName());
        record(own, parent, amount, g.getName());
        g.setSaved(own.getBalance());
        return ApiResponse.success(g, "Goal updated");
    }

    /** Returns the goal's account, creating it (and moving any earlier savings into it) if needed. */
    private Account goalAccount(SavingsGoal g) {
        if (g.getGoalAccountNumber() != null)
            return accounts.findByAccountNumberForUpdate(g.getGoalAccountNumber()).orElseThrow();
        Account parent = accounts.findByAccountNumberForUpdate(g.getAccountNumber()).orElseThrow();
        Account own = accounts.save(Account.builder()
            .accountNumber("GOL" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase())
            .user(parent.getUser()).accountType(Account.AccountType.SAVINGS).currency(parent.getCurrency())
            .status(Account.AccountStatus.ACTIVE).balance(g.getSaved()).availableBalance(BigDecimal.ZERO).build());
        g.setGoalAccountNumber(own.getAccountNumber());
        if (g.getSaved().signum() > 0) { // earlier version only reduced the parent's available balance
            parent.setBalance(parent.getBalance().subtract(g.getSaved()));
            record(parent, own, g.getSaved().negate(), g.getName());
            record(own, parent, g.getSaved(), g.getName());
        }
        return own;
    }

    private void record(Account account, Account other, BigDecimal amount, String goal) {
        transactions.save(Transaction.builder()
            .transactionReference("TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 15).toUpperCase())
            .account(account).recipientAccount(other.getAccountNumber())
            .transactionType(Transaction.TransactionType.TRANSFER).status(Transaction.TransactionStatus.COMPLETED)
            .amount(amount).balanceAfter(account.getBalance()).description("Savings goal: " + goal).build());
    }

    private BigDecimal money(String text) {
        if (text == null || !text.matches("-?\\d{1,12}(\\.\\d{1,2})?")) throw new AccountException("Invalid amount");
        return new BigDecimal(text);
    }
}
