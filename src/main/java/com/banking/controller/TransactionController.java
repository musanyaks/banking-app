package com.banking.controller;

import com.banking.dto.request.DepositRequest;
import com.banking.dto.request.TransferRequest;
import com.banking.dto.request.WithdrawRequest;
import com.banking.dto.response.ApiResponse;
import com.banking.dto.response.TransactionResponse;
import com.banking.entity.User;
import com.banking.repository.UserRepository;
import com.banking.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transaction Management", description = "Transaction management APIs")
@SecurityRequirement(name = "bearerAuth")
public class TransactionController {

    private final TransactionService transactionService;
    private final UserRepository userRepository;
    private final com.banking.repository.AccountRepository accountRepository;

    @PostMapping("/deposit")
    @Operation(summary = "Deposit money to account")
    public ResponseEntity<ApiResponse<TransactionResponse>> deposit(
            @Valid @RequestBody DepositRequest request) {

        TransactionResponse transaction = transactionService.deposit(request);
        return ResponseEntity.ok(ApiResponse.success(transaction, "Deposit successful"));
    }

    @PostMapping("/withdraw")
    @Operation(summary = "Withdraw money from account")
    public ResponseEntity<ApiResponse<TransactionResponse>> withdraw(
            @Valid @RequestBody WithdrawRequest request) {

        TransactionResponse transaction = transactionService.withdraw(request);
        return ResponseEntity.ok(ApiResponse.success(transaction, "Withdrawal successful"));
    }

    @PostMapping("/transfer")
    @Operation(summary = "Transfer money between accounts")
    public ResponseEntity<ApiResponse<TransactionResponse>> transfer(
            @Valid @RequestBody TransferRequest request,
            @AuthenticationPrincipal UserDetails me) {
        if (!accountRepository.existsByAccountNumberAndUserUsername(request.getFromAccountNumber(), me.getUsername()))
            throw new com.banking.exception.TransactionException("Source account not found");

        TransactionResponse transaction = transactionService.transfer(request);
        transaction.setBalanceAfter(null); // do not reveal the recipient balance
        return ResponseEntity.ok(ApiResponse.success(transaction, "Transfer successful"));
    }

    @GetMapping("/account/{accountId}")
    @Operation(summary = "Get transaction history for an account")
    public ResponseEntity<ApiResponse<Page<TransactionResponse>>> getAccountTransactions(
            @PathVariable Long accountId,
            @AuthenticationPrincipal UserDetails me,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        if (!accountRepository.existsByIdAndUserUsername(accountId, me.getUsername()))
            throw new com.banking.exception.AccountException("Account not found");
        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
            Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<TransactionResponse> transactions = transactionService.getAccountTransactions(accountId, pageable);
        return ResponseEntity.ok(ApiResponse.success(transactions, "Transactions retrieved successfully"));
    }

    @GetMapping("/user")
    @Operation(summary = "Get all transactions for authenticated user")
    public ResponseEntity<ApiResponse<Page<TransactionResponse>>> getUserTransactions(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        User user = userRepository.findByUsername(userDetails.getUsername())
            .orElseThrow(() -> new RuntimeException("User not found"));

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<TransactionResponse> transactions = transactionService.getUserTransactions(user.getId(), pageable);

        return ResponseEntity.ok(ApiResponse.success(transactions, "Transactions retrieved successfully"));
    }
}
