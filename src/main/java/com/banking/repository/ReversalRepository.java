package com.banking.repository;

import com.banking.entity.Reversal;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface ReversalRepository extends JpaRepository<Reversal, Long> {
    boolean existsByReferenceAndStatusIn(String reference, Collection<String> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reversal> findWithLockById(Long id);
}
