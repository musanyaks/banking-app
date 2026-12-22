package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "beneficiaries", uniqueConstraints = @UniqueConstraint(columnNames = {"owner", "accountNumber"}))
@Getter @Setter @NoArgsConstructor
public class Beneficiary {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String owner;
    private String name;
    private String accountNumber;
}
