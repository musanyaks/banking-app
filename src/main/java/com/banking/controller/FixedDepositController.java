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
import java.time.LocalDate;
import java.util.*;

@RestController
@RequiredArgsConstructor
@Transactional
public class FixedDepositController {
    private final FixedTermRepository terms;
    private final AccountRepository accounts;
    private final NotificationRepository notifications;

    @GetMapping("/api/fixed")
    public ApiResponse<List<FixedTerm>> mine(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(terms.findAll().stream().filter(t ->
            accounts.existsByAccountNumberAndUserUsername(t.getAccountNumber(), me.getUsername())).toList(), "OK");
    }

    /** The term is chosen once and cannot be changed. */
    @PostMapping("/api/fixed/{number}/term")
    public ApiResponse<FixedTerm> term(@AuthenticationPrincipal UserDetails me, @PathVariable String number,
            @RequestBody Map<String, String> body) {
        own(number, me);
        String months = body.getOrDefault("months", "");
        if (!Set.of("3", "6", "12", "24").contains(months)) throw new AccountException("Choose 3, 6, 12 or 24 months");
        if (terms.existsById(number)) throw new AccountException("The term is already set");
        FixedTerm t = new FixedTerm();
        t.setAccountNumber(number);
        t.setMaturity(LocalDate.now().plusMonths(Long.parseLong(months)));
        return ApiResponse.success(terms.save(t), "Locked until " + t.getMaturity());
    }

    @PostMapping("/api/fixed/{number}/request")
    public ApiResponse<Void> request(@AuthenticationPrincipal UserDetails me, @PathVariable String number,
            @RequestBody Map<String, String> body) {
        own(number, me);
        String reason = body.getOrDefault("reason", "").trim();
        if (reason.length() < 5 || reason.length() > 200) throw new AccountException("Give a reason (5 to 200 characters)");
        FixedTerm t = terms.findById(number).filter(x -> "LOCKED".equals(x.getStatus()))
            .orElseThrow(() -> new AccountException("Set a term first, or a request is already open"));
        t.setStatus("REQUESTED");
        t.setReason(reason);
        notifications.save(new Notification("STAFF", "Early withdrawal requested for " + number));
        return ApiResponse.success(null, "Sent to the bank manager");
    }

    @GetMapping("/api/bank/fixed")
    public ApiResponse<List<FixedTerm>> requests() {
        return ApiResponse.success(terms.findByStatus("REQUESTED"), "OK");
    }

    /** Managers and admins only (see SecurityConfig). */
    @PutMapping("/api/bank/fixed/{number}")
    public ApiResponse<Void> decide(@PathVariable String number, @RequestParam boolean approve) {
        FixedTerm t = terms.findById(number).filter(x -> "REQUESTED".equals(x.getStatus()))
            .orElseThrow(() -> new AccountException("No pending request"));
        t.setStatus(approve ? "RELEASED" : "LOCKED");
        String owner = accounts.findByAccountNumber(number).orElseThrow().getUser().getUsername();
        notifications.save(new Notification(owner, "Early withdrawal for " + number + (approve ? " was approved" : " was declined")));
        return ApiResponse.success(null, "Done");
    }

    private void own(String number, UserDetails me) {
        if (!accounts.existsByAccountNumberAndUserUsername(number, me.getUsername())
                || accounts.findByAccountNumber(number).orElseThrow().getAccountType() != Account.AccountType.FIXED_DEPOSIT)
            throw new AccountException("Fixed deposit account not found");
    }
}
