package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "fixed_terms")
@Getter @Setter @NoArgsConstructor
public class FixedTerm {
    @Id
    private String accountNumber;
    @Column(nullable = false)
    private LocalDate maturity;
    @Column(nullable = false)
    private String status = "LOCKED"; // LOCKED, REQUESTED or RELEASED
    private String reason;
}
