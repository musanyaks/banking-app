package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.Kyc;
import com.banking.exception.AccountException;
import com.banking.repository.KycRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequiredArgsConstructor
@Transactional
public class KycController {
    private final KycRepository records;
    private final com.banking.repository.NotificationRepository notifications;

    @GetMapping("/api/kyc")
    public ApiResponse<String> mine(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(records.findById(me.getUsername()).map(Kyc::getStatus).orElse("NOT SUBMITTED"), "OK");
    }

    @PostMapping("/api/kyc")
    public ApiResponse<Void> submit(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        String name = body.getOrDefault("fullName", "").trim();
        String id = body.getOrDefault("idNumber", "").trim();
        if (name.length() < 3 || name.length() > 100 || !id.matches("[A-Za-z0-9]{6,12}"))
            throw new AccountException("Enter a name and a made-up ID of 6 to 12 characters");
        Kyc k = records.findById(me.getUsername()).orElseGet(Kyc::new);
        if ("VERIFIED".equals(k.getStatus())) throw new AccountException("You are already verified");
        k.setUsername(me.getUsername());
        k.setFullName(name);
        k.setIdLast4(id.substring(id.length() - 4));
        k.setStatus("PENDING");
        records.save(k);
        notify("STAFF", "KYC waiting for review: " + me.getUsername());
        return ApiResponse.success(null, "Submitted for review");
    }

    @GetMapping("/api/bank/kyc")
    public ApiResponse<List<Kyc>> all() {
        return ApiResponse.success(records.findAll(), "OK");
    }

    @PutMapping("/api/bank/kyc/{username}")
    public ApiResponse<Void> decide(@PathVariable String username, @RequestParam boolean approve) {
        Kyc k = records.findById(username).filter(x -> "PENDING".equals(x.getStatus()))
            .orElseThrow(() -> new AccountException("Nothing pending for that customer"));
        k.setStatus(approve ? "VERIFIED" : "REJECTED");
        notify(username, approve ? "Your identity is verified" : "Your identity check was rejected");
        return ApiResponse.success(null, "Done");
    }

    private void notify(String recipient, String message) {
        notifications.save(new com.banking.entity.Notification(recipient, message));
    }
}
