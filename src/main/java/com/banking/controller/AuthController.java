package com.banking.controller;

import com.banking.dto.request.LoginRequest;
import com.banking.dto.request.RegisterRequest;
import com.banking.dto.response.ApiResponse;
import com.banking.dto.response.JwtResponse;
import com.banking.dto.response.UserResponse;
import com.banking.entity.Role;
import com.banking.entity.User;
import com.banking.repository.RoleRepository;
import com.banking.repository.UserRepository;
import com.banking.security.JwtUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder encoder;
    private final JwtUtils jwtUtils;
    private final com.banking.repository.RecoveryCodeRepository recoveryCodes;
    private final com.banking.repository.TwoFactorRepository twoFactor;
    // username -> {failed attempts, time of last failure}; resets when the app restarts
    private final java.util.Map<String, long[]> failures = new java.util.concurrent.ConcurrentHashMap<>();

    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        String key = loginRequest.getUsername();
        long now = System.currentTimeMillis();
        long[] f = failures.get(key);
        if (f != null && now - f[1] > 900_000) { failures.remove(key); f = null; }
        if (f != null && f[0] >= 5)
            return ResponseEntity.status(429).body(ApiResponse.error("Too many attempts. Try again in 15 minutes."));
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(key, loginRequest.getPassword()));
            var second = twoFactor.findById(authentication.getName()).filter(t -> t.isEnabled());
            if (second.isPresent() && !com.banking.security.Totp.matches(second.get().getSecret(),
                    String.valueOf(loginRequest.getCode()))
                    && recoveryCodes.use(authentication.getName(),
                        RecoveryController.hash(String.valueOf(loginRequest.getCode()))) != 1)
                throw new org.springframework.security.authentication.BadCredentialsException("Wrong code");
        } catch (org.springframework.security.core.AuthenticationException e) {
            failures.merge(key, new long[]{1, now}, (old, x) -> new long[]{old[0] + 1, now});
            throw e;
        }
        failures.remove(key);

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtUtils.generateJwtToken(authentication);

        User user = userRepository.findByUsername(loginRequest.getUsername())
            .orElseThrow(() -> new RuntimeException("User not found"));

        Set<String> roles = user.getRoles().stream()
            .map(role -> role.getName().name())
            .collect(Collectors.toSet());

        return ResponseEntity.ok(JwtResponse.builder()
            .token(jwt)
            .id(user.getId())
            .username(user.getUsername())
            .email(user.getEmail())
            .roles(roles)
            .build());
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody RegisterRequest signUpRequest) {
        if (userRepository.existsByUsername(signUpRequest.getUsername())) {
            return ResponseEntity.badRequest()
                .body(ApiResponse.error("Error: Username is already taken!"));
        }

        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            return ResponseEntity.badRequest()
                .body(ApiResponse.error("Error: Email is already in use!"));
        }

        User user = User.builder()
            .username(signUpRequest.getUsername())
            .email(signUpRequest.getEmail())
            .password(encoder.encode(signUpRequest.getPassword()))
            .firstName(signUpRequest.getFirstName())
            .lastName(signUpRequest.getLastName())
            .phoneNumber(signUpRequest.getPhoneNumber())
            .status(User.UserStatus.ACTIVE)
            .build();

        Set<Role> roles = new HashSet<>();
        Role userRole = roleRepository.findByName(Role.RoleName.ROLE_CUSTOMER)
            .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
        roles.add(userRole);
        user.setRoles(roles);

        userRepository.save(user);

        return ResponseEntity.ok(ApiResponse.success(UserResponse.fromEntity(user), "User registered successfully!"));
    }
}
