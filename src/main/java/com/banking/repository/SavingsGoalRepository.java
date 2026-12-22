package com.banking.repository;

import com.banking.entity.SavingsGoal;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<SavingsGoal> findByOwner(String owner);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SavingsGoal> findByIdAndOwner(Long id, String owner);
}
