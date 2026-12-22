package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.Beneficiary;
import com.banking.exception.AccountException;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Transactional
public class ProfileController {
    private final UserRepository users;
    private final AccountRepository accounts;
    private final BeneficiaryRepository beneficiaries;
    private final PasswordEncoder encoder;

    @GetMapping("/beneficiaries")
    public ApiResponse<List<Beneficiary>> list(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(beneficiaries.findByOwner(me.getUsername()), "OK");
    }

    @PostMapping("/beneficiaries")
    public ApiResponse<Beneficiary> add(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        String name = body.getOrDefault("name", "").trim();
        String number = body.getOrDefault("accountNumber", "").trim();
        if (name.isEmpty() || name.length() > 100) throw new AccountException("Enter a name");
        if (!accounts.existsByAccountNumber(number)) throw new AccountException("Account not found");
        if (beneficiaries.existsByOwnerAndAccountNumber(me.getUsername(), number))
            throw new AccountException("Already saved");
        Beneficiary b = new Beneficiary();
        b.setOwner(me.getUsername());
        b.setName(name);
        b.setAccountNumber(number);
        return ApiResponse.success(beneficiaries.save(b), "Saved");
    }

    @DeleteMapping("/beneficiaries/{id}")
    public ApiResponse<Void> remove(@AuthenticationPrincipal UserDetails me, @PathVariable Long id) {
        beneficiaries.delete(beneficiaries.findByIdAndOwner(id, me.getUsername())
            .orElseThrow(() -> new AccountException("Beneficiary not found")));
        return ApiResponse.success(null, "Removed");
    }

    @PutMapping("/me/password")
    public ApiResponse<Void> password(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        var user = users.findByUsername(me.getUsername()).orElseThrow();
        String next = body.getOrDefault("newPassword", "");
        if (!encoder.matches(body.getOrDefault("currentPassword", ""), user.getPassword()))
            throw new AccountException("Current password is wrong");
        if (!next.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,72}$"))
            throw new AccountException("Use 8+ characters with upper, lower, number and @$!%*?&");
        user.setPassword(encoder.encode(next));
        return ApiResponse.success(null, "Password changed");
    }
}
