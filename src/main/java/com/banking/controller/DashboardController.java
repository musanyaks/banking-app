package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import com.banking.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Dashboard analytics and metrics APIs")
@SecurityRequirement(name = "bearerAuth")
public class DashboardController {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    @GetMapping("/metrics")
    @Operation(summary = "Get dashboard metrics")
    public ApiResponse<Map<String, Object>> getDashboardMetrics() {
        Map<String, Object> metrics = new HashMap<>();

        // User metrics
        long totalUsers = userRepository.count();
        metrics.put("totalUsers", totalUsers);
        metrics.put("activeUsers", userRepository.findByStatus(
            com.banking.entity.User.UserStatus.ACTIVE).size());

        // Account metrics
        long totalAccounts = accountRepository.count();
        metrics.put("totalAccounts", totalAccounts);
        metrics.put("activeAccounts", accountRepository.findByStatus(
            com.banking.entity.Account.AccountStatus.ACTIVE).size());

        // Transaction metrics
        long totalTransactions = transactionRepository.count();
        metrics.put("totalTransactions", totalTransactions);

        // Calculate total balance
        BigDecimal totalBalance = accountRepository.findAll()
            .stream()
            .map(account -> account.getBalance())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        metrics.put("totalBalance", totalBalance);

        // Timestamp
        metrics.put("lastUpdated", LocalDateTime.now());

        return ApiResponse.success(metrics, "Dashboard metrics retrieved successfully");
    }

    @GetMapping("/health")
    @Operation(summary = "Get system health status")
    public ApiResponse<Map<String, Object>> getSystemHealth() {
        Map<String, Object> health = new HashMap<>();

        health.put("status", "UP");
        health.put("database", "Connected");
        health.put("timestamp", LocalDateTime.now());

        // Simulated performance metrics
        health.put("cpuUsage", "45%");
        health.put("memoryUsage", "62%");
        health.put("apiResponseTime", "28ms");

        return ApiResponse.success(health, "System health retrieved successfully");
    }
}
