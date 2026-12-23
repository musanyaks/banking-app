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

    @GetMapping("/api/support")
    public ApiResponse<List<SupportMessage>> mine(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(messages.findByCustomerOrderById(me.getUsername()), "OK");
    }

    @PostMapping("/api/support")
    public ApiResponse<Void> ask(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        messages.save(new SupportMessage(me.getUsername(), me.getUsername(), text(body)));
        notifications.save(new Notification("STAFF", "New support message from " + me.getUsername()));
        return ApiResponse.success(null, "Sent");
    }

    @GetMapping("/api/bank/support")
    public ApiResponse<List<SupportMessage>> all() {
        return ApiResponse.success(messages.findTop200ByOrderByIdDesc(), "OK");
    }

    @PostMapping("/api/bank/support")
    public ApiResponse<Void> reply(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        String customer = body.getOrDefault("customer", "");
        if (messages.findByCustomerOrderById(customer).isEmpty())
            throw new AccountException("That customer has not sent a message");
        messages.save(new SupportMessage(customer, me.getUsername(), text(body)));
        notifications.save(new Notification(customer, "The bank replied to your support message"));
        return ApiResponse.success(null, "Sent");
    }

    private String text(Map<String, String> body) {
        String text = body.getOrDefault("text", "").trim();
        if (text.isEmpty() || text.length() > 500) throw new AccountException("Write 1 to 500 characters");
        return text;
    }
}
