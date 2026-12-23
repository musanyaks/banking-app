package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.Transaction;
import com.banking.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/** Simple rule-based flags for staff to review. They do not block anything. */
@RestController
@RequiredArgsConstructor
public class AlertController {
    private final TransactionRepository transactions;

    @GetMapping("/api/bank/alerts")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> alerts() {
        LocalDateTime since = LocalDateTime.now().minusDays(1);
        var recent = transactions.findAll(PageRequest.of(0, 500, Sort.by("createdAt").descending())).stream()
            .filter(t -> t.getCreatedAt().isAfter(since)).toList();
        List<Map<String, Object>> flags = new ArrayList<>();
        for (Transaction t : recent) {
            String currency = t.getAccount().getCurrency();
            if (t.getAmount().abs().compareTo(new BigDecimal("KES".equals(currency) ? "50000" : "500")) >= 0)
                flags.add(flag(t, "Large amount"));
            // five or more outgoing payments from one account within the 10 minutes ending here
            if (t.getAmount().signum() < 0 && recent.stream().filter(o -> o.getAmount().signum() < 0
                    && o.getAccount().getId().equals(t.getAccount().getId())
                    && !o.getCreatedAt().isAfter(t.getCreatedAt())
                    && o.getCreatedAt().isAfter(t.getCreatedAt().minusMinutes(10))).count() >= 5)
                flags.add(flag(t, "Many payments in 10 minutes"));
        }
        return ApiResponse.success(flags, "OK");
    }

    private Map<String, Object> flag(Transaction t, String rule) {
        return Map.of("rule", rule, "reference", t.getTransactionReference(),
            "account", t.getAccount().getAccountNumber(), "amount", t.getAmount(),
            "time", t.getCreatedAt().toString());
    }
}
