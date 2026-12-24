package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "loans")
@Getter @Setter @NoArgsConstructor
public class Loan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String owner;
    private String accountNumber;
    private BigDecimal amount;
    private BigDecimal outstanding;
    private String status = "PENDING";
    private BigDecimal autoAmount;
    private java.time.LocalDate nextDue;
}
