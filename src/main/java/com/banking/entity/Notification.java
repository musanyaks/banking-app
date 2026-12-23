package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Getter @NoArgsConstructor
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String recipient; // a username, or STAFF for all bank users
    private String message;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Notification(String recipient, String message) {
        this.recipient = recipient;
        this.message = message;
    }
}
