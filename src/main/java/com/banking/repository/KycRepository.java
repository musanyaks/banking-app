package com.banking.repository;

import com.banking.entity.Kyc;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KycRepository extends JpaRepository<Kyc, String> {
    boolean existsByUsernameAndStatus(String username, String status);
}
