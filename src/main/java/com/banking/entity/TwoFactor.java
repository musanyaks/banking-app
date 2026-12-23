package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "two_factor")
@Getter @Setter @NoArgsConstructor
public class TwoFactor {
    @Id
    private String username;
    private String secret;
    private boolean enabled;
}
