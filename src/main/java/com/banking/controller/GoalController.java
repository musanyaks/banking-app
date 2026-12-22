package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.SavingsGoal;
import com.banking.exception.AccountException;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

/** Saved money stays in the account but is removed from the available balance. */
@RestController
@RequestMapping("/api/goals")
@RequiredArgsConstructor
@Transactional
public class GoalController {
    private final SavingsGoalRepository goals;
    private final AccountRepository accounts;

    @GetMapping
    public ApiResponse<List<SavingsGoal>> list(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(goals.findByOwner(me.getUsername()), "OK");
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
        return ApiResponse.success(goals.save(g), "Goal created");
    }

    /** A positive amount saves; a negative amount releases. */
    @PostMapping("/{id}/move")
    public ApiResponse<SavingsGoal> move(@AuthenticationPrincipal UserDetails me, @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        SavingsGoal g = goals.findByIdAndOwner(id, me.getUsername())
            .orElseThrow(() -> new AccountException("Goal not found"));
        BigDecimal amount = money(body.get("amount"));
        var account = accounts.findByAccountNumberForUpdate(g.getAccountNumber()).orElseThrow();
        if (!"ACTIVE".equals(account.getStatus().name())) throw new AccountException("Account is not active");
        if (amount.signum() == 0 || amount.compareTo(account.getAvailableBalance()) > 0)
            throw new AccountException("Not enough available money");
        if (g.getSaved().add(amount).signum() < 0) throw new AccountException("The goal holds less than that");
        g.setSaved(g.getSaved().add(amount));
        account.setAvailableBalance(account.getAvailableBalance().subtract(amount));
        return ApiResponse.success(g, "Goal updated");
    }

    private BigDecimal money(String text) {
        if (text == null || !text.matches("-?\\d{1,12}(\\.\\d{1,2})?")) throw new AccountException("Invalid amount");
        return new BigDecimal(text);
    }
}
