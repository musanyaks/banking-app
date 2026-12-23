package com.banking.repository;

import com.banking.entity.Card;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface CardRepository extends JpaRepository<Card, Long> {
    List<Card> findByOwner(String owner);
    Optional<Card> findByIdAndOwner(Long id, String owner);
}
