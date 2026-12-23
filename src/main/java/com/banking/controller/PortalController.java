package com.banking.controller;

import com.banking.dto.response.*;
import com.banking.entity.*;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Transactional
public class PortalController {
    private final UserRepository users;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final AuditLogRepository audit;
    private final LedgerRepository ledger;

    @GetMapping("/bank/ledger/mismatches")
    public ApiResponse<List<String>> mismatches() {
        return ApiResponse.success(ledger.mismatches(), "OK");
    }

    @GetMapping("/bank/audit")
    public ApiResponse<List<AuditLog>> audit() {
        return ApiResponse.success(audit.findTop100ByOrderByIdDesc(), "OK");
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(UserResponse.fromEntity(users.findByUsername(me.getUsername()).orElseThrow()), "OK");
    }

    @GetMapping("/bank/customers")
    public ApiResponse<List<UserResponse>> customers() {
        return ApiResponse.success(users.findByRole(Role.RoleName.ROLE_CUSTOMER).stream()
            .map(UserResponse::fromEntity).toList(), "OK");
    }

    @PutMapping("/bank/customers/{id}/status")
    public ApiResponse<UserResponse> status(@PathVariable Long id, @RequestParam User.UserStatus status) {
        User u = users.findById(id).orElseThrow();
        if (u.getRoles().stream().anyMatch(r -> r.getName() != Role.RoleName.ROLE_CUSTOMER))
            throw new com.banking.exception.AccountException("Only customers can be changed");
        u.setStatus(status);
        return ApiResponse.success(UserResponse.fromEntity(u), "Customer updated");
    }

    @GetMapping("/bank/accounts")
    public ApiResponse<List<Map<String, Object>>> accounts() {
        return ApiResponse.success(accounts.findAll().stream().map(a -> Map.<String, Object>of(
            "accountNumber", a.getAccountNumber(),
            "owner", a.getUser().getFirstName() + " " + a.getUser().getLastName(),
            "accountType", a.getAccountType(), "status", a.getStatus(),
            "balance", a.getBalance(), "currency", a.getCurrency())).toList(), "OK");
    }

    @GetMapping("/bank/transactions")
    public ApiResponse<List<TransactionResponse>> transactions() {
        return ApiResponse.success(transactions.findAll(PageRequest.of(0, 100, Sort.by("createdAt").descending()))
            .map(TransactionResponse::fromEntity).getContent(), "OK");
    }
}
