package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.Notification;
import com.banking.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationRepository notifications;

    @GetMapping("/api/notifications")
    public ApiResponse<List<Notification>> mine(Authentication me) {
        boolean staff = me.getAuthorities().stream().anyMatch(a -> !a.getAuthority().equals("ROLE_CUSTOMER"));
        List<String> recipients = staff ? List.of(me.getName(), "STAFF") : List.of(me.getName());
        return ApiResponse.success(notifications.findTop50ByRecipientInOrderByIdDesc(recipients), "OK");
    }
}
