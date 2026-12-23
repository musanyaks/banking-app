package com.banking.repository;

import com.banking.entity.TwoFactor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TwoFactorRepository extends JpaRepository<TwoFactor, String> {}
