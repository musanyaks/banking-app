package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

/** Simulated card. Only a masked number is stored; there is no real card number or CVV. */
@Entity
@Table(name = "cards")
@Getter @Setter @NoArgsConstructor
public class Card {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String owner;
    private String accountNumber;
    private String masked;
    private BigDecimal purchaseLimit;
    private boolean frozen;
}
