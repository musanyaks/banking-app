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
import java.util.*;

/** Plain text messages between a customer and bank staff. */
@RestController
@RequiredArgsConstructor
@Transactional
public class SupportController {
    private final SupportRepository messages;
    private final NotificationRepository notifications;
    private final UserRepository users;

    @GetMapping("/api/support")
    public ApiResponse<List<SupportMessage>> mine(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(messages.findByCustomerOrderById(me.getUsername()), "OK");
    }

    @PostMapping("/api/support")
    public ApiResponse<Void> ask(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        messages.save(new SupportMessage(me.getUsername(), me.getUsername(), text(body)));
        notifications.save(new Notification("STAFF", preview(me.getUsername() + " wrote: " + text(body))));
        return ApiResponse.success(null, "Sent");
    }

    @GetMapping("/api/bank/support")
    public ApiResponse<List<SupportMessage>> all() {
        return ApiResponse.success(messages.findTop200ByOrderByIdDesc(), "OK");
    }

    @PostMapping("/api/bank/support")
    public ApiResponse<Void> reply(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        String customer = body.getOrDefault("customer", "");
        if (!users.existsByUsername(customer)) throw new AccountException("No user with that username");
        messages.save(new SupportMessage(customer, me.getUsername(), text(body)));
        notifications.save(new Notification(customer, preview("Bank replied: " + text(body))));
        return ApiResponse.success(null, "Sent");
    }

    // notification messages are limited to 255 characters
    private String preview(String message) {
        return message.length() <= 250 ? message : message.substring(0, 247) + "...";
    }

    private String text(Map<String, String> body) {
        String text = body.getOrDefault("text", "").trim();
        if (text.isEmpty() || text.length() > 500) throw new AccountException("Write 1 to 500 characters");
        return text;
    }
}
