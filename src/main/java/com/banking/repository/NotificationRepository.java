package com.banking.repository;

import com.banking.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop50ByRecipientInOrderByIdDesc(Collection<String> recipients);
}
