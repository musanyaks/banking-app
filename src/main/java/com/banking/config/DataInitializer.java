package com.banking.config;

import com.banking.entity.Role;
import com.banking.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final com.banking.repository.UserRepository users;
    private final org.springframework.security.crypto.password.PasswordEncoder encoder;

    @org.springframework.beans.factory.annotation.Value("${BANK_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Override
    public void run(String... args) throws Exception {
        // Initialize default roles
        for (Role.RoleName roleName : Role.RoleName.values()) {
            if (roleRepository.findByName(roleName).isEmpty()) {
                Role role = Role.builder().name(roleName).build();
                roleRepository.save(role);
                log.info("Created role: {}", roleName);
            }
        }
    
        if (!adminPassword.isBlank() && !users.existsByUsername("bankadmin")) {
            users.save(com.banking.entity.User.builder().username("bankadmin").email("admin@bank.local")
                .password(encoder.encode(adminPassword)).firstName("Bank").lastName("Admin")
                .phoneNumber("+254700000000").status(com.banking.entity.User.UserStatus.ACTIVE)
                .roles(new java.util.HashSet<>(java.util.List.of(
                    roleRepository.findByName(Role.RoleName.ROLE_ADMIN).orElseThrow()))).build());
        }
    }
}
