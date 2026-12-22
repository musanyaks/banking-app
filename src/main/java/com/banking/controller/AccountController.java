package com.banking.controller;

import com.banking.dto.request.CreateAccountRequest;
import com.banking.dto.response.AccountResponse;
import com.banking.dto.response.ApiResponse;
import com.banking.entity.User;
import com.banking.repository.UserRepository;
import com.banking.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Tag(name = "Account Management", description = "Account management APIs")
@SecurityRequirement(name = "bearerAuth")
public class AccountController {

    private final AccountService accountService;
    private final UserRepository userRepository;
    private final com.banking.repository.AccountRepository accountRepository;

    @PostMapping
    @Operation(summary = "Create a new bank account")
    public ResponseEntity<ApiResponse<AccountResponse>> createAccount(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CreateAccountRequest request) {

        User user = userRepository.findByUsername(userDetails.getUsername())
            .orElseThrow(() -> new RuntimeException("User not found"));

        request.setInitialDeposit(java.math.BigDecimal.ZERO); // money enters only through a teller
        AccountResponse account = accountService.createAccount(user.getId(), request);
        return ResponseEntity.ok(ApiResponse.success(account, "Account created successfully"));
    }

    @GetMapping("/{accountNumber}")
    @Operation(summary = "Get account by account number")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccount(@PathVariable String accountNumber,
            @AuthenticationPrincipal UserDetails me) {
        if (!accountRepository.existsByAccountNumberAndUserUsername(accountNumber, me.getUsername()))
            throw new com.banking.exception.AccountException("Account not found");
        AccountResponse account = accountService.getAccountByNumber(accountNumber);
        return ResponseEntity.ok(ApiResponse.success(account, "Account retrieved successfully"));
    }

    @GetMapping
    @Operation(summary = "Get all accounts for authenticated user")
    public ResponseEntity<ApiResponse<List<AccountResponse>>> getUserAccounts(
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = userRepository.findByUsername(userDetails.getUsername())
            .orElseThrow(() -> new RuntimeException("User not found"));

        List<AccountResponse> accounts = accountService.getUserAccounts(user.getId());
        return ResponseEntity.ok(ApiResponse.success(accounts, "Accounts retrieved successfully"));
    }

    @PutMapping("/{accountNumber}/status")
    @Operation(summary = "Update account status")
    public ResponseEntity<ApiResponse<AccountResponse>> updateAccountStatus(
            @PathVariable String accountNumber,
            @RequestParam String status) {

        AccountResponse account = accountService.updateAccountStatus(
            accountNumber, 
            com.banking.entity.Account.AccountStatus.valueOf(status)
        );
        return ResponseEntity.ok(ApiResponse.success(account, "Account status updated successfully"));
    }
}
