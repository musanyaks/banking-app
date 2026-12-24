package com.banking.repository;

import com.banking.entity.FixedTerm;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FixedTermRepository extends JpaRepository<FixedTerm, String> {
    List<FixedTerm> findByStatus(String status);
}
