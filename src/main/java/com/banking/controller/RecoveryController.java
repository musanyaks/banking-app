package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.*;
import com.banking.exception.AccountException;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** One-time codes for a forgotten password or a lost authenticator. */
@RestController
@RequiredArgsConstructor
@Transactional
public class RecoveryController {
    private final RecoveryCodeRepository codes;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public static String hash(String code) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(code.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** New codes replace old ones and are shown only once. The password is required. */
    @PostMapping("/api/me/recovery-codes")
    public ApiResponse<List<String>> create(@AuthenticationPrincipal UserDetails me,
            @RequestBody Map<String, String> body) {
        User user = users.findByUsername(me.getUsername()).orElseThrow();
        if (!encoder.matches(body.getOrDefault("password", ""), user.getPassword()))
            throw new AccountException("Wrong password");
        codes.deleteByUsername(me.getUsername());
        var random = new SecureRandom();
        List<String> plain = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            byte[] bytes = new byte[8];
            random.nextBytes(bytes);
            String code = HexFormat.of().formatHex(bytes);
            plain.add(code);
            codes.save(new RecoveryCode(me.getUsername(), hash(code)));
        }
        return ApiResponse.success(plain, "Save these codes now");
    }

    @PostMapping("/api/auth/reset")
    public ApiResponse<Void> reset(@RequestBody Map<String, String> body) {
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("newPassword", "");
        if (!password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,72}$"))
            throw new AccountException("Use 8+ characters with upper, lower, number and @$!%*?&");
        // same message for unknown users and bad codes
        if (codes.use(username, hash(body.getOrDefault("code", ""))) != 1)
            throw new AccountException("Invalid username or recovery code");
        users.findByUsername(username).orElseThrow().setPassword(encoder.encode(password));
        return ApiResponse.success(null, "Password changed");
    }
}
