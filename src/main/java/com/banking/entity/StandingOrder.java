package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "standing_orders")
@Getter @Setter @NoArgsConstructor
public class StandingOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String owner;
    private String fromAccount;
    private String toAccount;
    private BigDecimal amount;
    private String frequency;
    private LocalDate startDate;
    private LocalDate nextRun;
    private int runs;
    private String lastResult = "Not run yet";
}
