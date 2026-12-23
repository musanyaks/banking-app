package com.banking.repository;

import com.banking.entity.SupportMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SupportRepository extends JpaRepository<SupportMessage, Long> {
    List<SupportMessage> findByCustomerOrderById(String customer);
    List<SupportMessage> findTop200ByOrderByIdDesc();
}
