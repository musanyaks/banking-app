package com.banking.repository;

import com.banking.entity.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    List<Beneficiary> findByOwner(String owner);
    Optional<Beneficiary> findByIdAndOwner(Long id, String owner);
    boolean existsByOwnerAndAccountNumber(String owner, String accountNumber);
}
