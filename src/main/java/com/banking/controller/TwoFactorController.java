package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.TwoFactor;
import com.banking.exception.AccountException;
import com.banking.repository.TwoFactorRepository;
import com.banking.security.Totp;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/me/2fa")
@RequiredArgsConstructor
public class TwoFactorController {
    private final TwoFactorRepository repository;

    @PostMapping("/setup")
    public ApiResponse<String> setup(@AuthenticationPrincipal UserDetails me) {
        TwoFactor t = repository.findById(me.getUsername()).orElseGet(TwoFactor::new);
        if (t.isEnabled()) throw new AccountException("Two-factor login is already on");
        t.setUsername(me.getUsername());
        t.setSecret(Totp.newSecret());
        repository.save(t);
        return ApiResponse.success(t.getSecret(), "Add this key to your authenticator app");
    }

    /** on=true turns it on, on=false turns it off. Both need a current code. */
    @PostMapping
    public ApiResponse<Void> toggle(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        TwoFactor t = repository.findById(me.getUsername())
            .orElseThrow(() -> new AccountException("Get a setup key first"));
        if (!Totp.matches(t.getSecret(), body.getOrDefault("code", ""))) throw new AccountException("Wrong code");
        t.setEnabled("true".equals(body.get("on")));
        repository.save(t);
        return ApiResponse.success(null, t.isEnabled() ? "Two-factor login is on" : "Two-factor login is off");
    }
}
