package com.banking.repository;

import com.banking.entity.Loan;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByOwner(String owner);
    boolean existsByOwnerAndStatusIn(String owner, Collection<String> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Loan> findWithLockById(Long id);
}
