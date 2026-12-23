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

    // second staff member, so one person cannot both request and approve
    @org.springframework.beans.factory.annotation.Value("${BANK_CHECKER_PASSWORD:}")
    private String checkerPassword;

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
    
        staff("bankadmin", "admin@bank.local", "+254700000000", adminPassword);
        staff("bankchecker", "checker@bank.local", "+254700000001", checkerPassword);
    }

    private void staff(String name, String email, String phone, String password) {
        if (password.isBlank() || users.existsByUsername(name)) return;
        users.save(com.banking.entity.User.builder().username(name).email(email)
            .password(encoder.encode(password)).firstName("Bank").lastName("Staff")
            .phoneNumber(phone).status(com.banking.entity.User.UserStatus.ACTIVE)
            .roles(new java.util.HashSet<>(java.util.List.of(
                roleRepository.findByName(Role.RoleName.ROLE_ADMIN).orElseThrow()))).build());
    }
}
