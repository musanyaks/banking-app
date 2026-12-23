package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "reversals")
@Getter @Setter @NoArgsConstructor
public class Reversal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String reference;
    private String reason;
    private String requestedBy;
    private String decidedBy;
    private String status = "PENDING";
}
