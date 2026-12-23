package com.banking.controller;

import com.banking.dto.request.TransferRequest;
import com.banking.dto.response.ApiResponse;
import com.banking.entity.StandingOrder;
import com.banking.exception.AccountException;
import com.banking.repository.*;
import com.banking.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/standing-orders")
@RequiredArgsConstructor
public class StandingOrderController {
    private static final ZoneId ZONE = ZoneId.of("Africa/Nairobi");
    private final StandingOrderRepository orders;
    private final AccountRepository accounts;
    private final TransactionService transactions;
    private final TransactionTemplate tx;

    @GetMapping
    public ApiResponse<List<StandingOrder>> list(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(orders.findByOwner(me.getUsername()), "OK");
    }

    @PostMapping
    public ApiResponse<StandingOrder> create(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        String from = body.getOrDefault("fromAccount", "");
        String to = body.getOrDefault("toAccount", "").trim();
        String amount = body.getOrDefault("amount", "");
        String frequency = body.getOrDefault("frequency", "");
        if (!accounts.existsByAccountNumberAndUserUsername(from, me.getUsername()))
            throw new AccountException("Account not found");
        if (from.equals(to) || !accounts.existsByAccountNumber(to)) throw new AccountException("Check the destination account");
        if (!amount.matches("\\d{1,7}(\\.\\d{1,2})?") || new BigDecimal(amount).signum() == 0)
            throw new AccountException("Invalid amount");
        if (!Set.of("DAILY", "WEEKLY", "MONTHLY").contains(frequency)) throw new AccountException("Choose a frequency");
        LocalDate start = LocalDate.parse(body.getOrDefault("startDate", ""));
        if (start.isBefore(LocalDate.now(ZONE))) throw new AccountException("Start date is in the past");
        StandingOrder o = new StandingOrder();
        o.setOwner(me.getUsername());
        o.setFromAccount(from);
        o.setToAccount(to);
        o.setAmount(new BigDecimal(amount));
        o.setFrequency(frequency);
        o.setStartDate(start);
        o.setNextRun(start);
        return ApiResponse.success(orders.save(o), "Standing order created");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> cancel(@AuthenticationPrincipal UserDetails me, @PathVariable Long id) {
        orders.delete(orders.findByIdAndOwner(id, me.getUsername())
            .orElseThrow(() -> new AccountException("Standing order not found")));
        return ApiResponse.success(null, "Cancelled");
    }

    /** Checks every minute. A failed payment is noted and tried again on the next due date. */
    @Scheduled(fixedDelay = 60_000)
    public void runDue() {
        LocalDate today = LocalDate.now(ZONE);
        for (StandingOrder due : orders.findByNextRunLessThanEqual(today)) {
            try {
                tx.executeWithoutResult(s -> {
                    var request = new TransferRequest();
                    request.setFromAccountNumber(due.getFromAccount());
                    request.setToAccountNumber(due.getToAccount());
                    request.setAmount(due.getAmount());
                    request.setDescription("Standing order");
                    transactions.transfer(request);
                    advance(due.getId(), "Paid " + today);
                });
            } catch (Exception e) {
                tx.executeWithoutResult(s -> advance(due.getId(), "Failed " + today + ": " + e.getMessage()));
            }
        }
    }

    private void advance(Long id, String result) {
        orders.findById(id).ifPresent(o -> {
            o.setRuns(o.getRuns() + 1);
            LocalDate s = o.getStartDate();
            o.setNextRun(switch (o.getFrequency()) {
                case "DAILY" -> s.plusDays(o.getRuns());
                case "WEEKLY" -> s.plusWeeks(o.getRuns());
                default -> s.plusMonths(o.getRuns());
            });
            o.setLastResult(result.substring(0, Math.min(result.length(), 250)));
        });
    }
}
