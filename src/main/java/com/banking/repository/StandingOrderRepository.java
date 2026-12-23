package com.banking.repository;

import com.banking.entity.StandingOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.*;

public interface StandingOrderRepository extends JpaRepository<StandingOrder, Long> {
    List<StandingOrder> findByOwner(String owner);
    Optional<StandingOrder> findByIdAndOwner(Long id, String owner);
    List<StandingOrder> findByNextRunLessThanEqual(LocalDate date);
}
