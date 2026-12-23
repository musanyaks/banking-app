package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "recovery_codes")
@Getter @NoArgsConstructor
public class RecoveryCode {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    private String hash;

    public RecoveryCode(String username, String hash) {
        this.username = username;
        this.hash = hash;
    }
}
