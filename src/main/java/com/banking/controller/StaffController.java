package com.banking.controller;

import com.banking.dto.response.*;
import com.banking.entity.*;
import com.banking.exception.AccountException;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/** Admin only (see SecurityConfig). */
@RestController
@RequestMapping("/api/bank/users")
@RequiredArgsConstructor
@Transactional
public class StaffController {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;

    @GetMapping
    public ApiResponse<List<UserResponse>> list() {
        return ApiResponse.success(users.findAll().stream()
            .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName() != Role.RoleName.ROLE_CUSTOMER))
            .map(UserResponse::fromEntity).toList(), "OK");
    }

    @PostMapping
    public ApiResponse<UserResponse> create(@RequestBody Map<String, String> body) {
        String username = body.getOrDefault("username", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String password = body.getOrDefault("password", "");
        String first = body.getOrDefault("firstName", "").trim();
        String last = body.getOrDefault("lastName", "").trim();
        String phone = body.getOrDefault("phoneNumber", "").trim();
        String role = body.getOrDefault("role", "");
        if (!username.matches("[A-Za-z0-9_]{3,30}") || !email.matches("[^@\\s]+@[^@\\s]+")
                || first.isEmpty() || last.isEmpty() || !phone.matches("\\+?\\d{10,15}"))
            throw new AccountException("Check the name, username, email and phone");
        if (!password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,72}$"))
            throw new AccountException("Use 8+ characters with upper, lower, number and @$!%*?&");
        if (!Set.of("ROLE_STAFF", "ROLE_MANAGER", "ROLE_ADMIN").contains(role))
            throw new AccountException("Choose a role");
        if (users.existsByUsername(username) || users.existsByEmail(email))
            throw new AccountException("Username or email is already used");
        User user = users.save(User.builder().username(username).email(email).password(encoder.encode(password))
            .firstName(first).lastName(last).phoneNumber(phone).status(User.UserStatus.ACTIVE)
            .roles(new HashSet<>(List.of(roles.findByName(Role.RoleName.valueOf(role)).orElseThrow()))).build());
        return ApiResponse.success(UserResponse.fromEntity(user), "User created");
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Void> status(@AuthenticationPrincipal UserDetails me, @PathVariable Long id,
            @RequestParam User.UserStatus status) {
        User user = users.findById(id).orElseThrow();
        if (user.getUsername().equals(me.getUsername())) throw new AccountException("You cannot change yourself");
        user.setStatus(status);
        return ApiResponse.success(null, "User updated");
    }
}
