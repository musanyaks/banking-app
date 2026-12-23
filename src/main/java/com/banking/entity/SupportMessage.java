package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "support_messages")
@Getter @NoArgsConstructor
public class SupportMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String customer;
    private String sender;
    @Column(length = 500)
    private String text;
    private LocalDateTime createdAt = LocalDateTime.now();

    public SupportMessage(String customer, String sender, String text) {
        this.customer = customer;
        this.sender = sender;
        this.text = text;
    }
}
