package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One line of a journal. Every journal's lines add up to zero. Never updated or deleted. */
@Entity
@Table(name = "ledger_entries")
@Getter @NoArgsConstructor
public class LedgerEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String journal;
    private String account;
    private BigDecimal amount;
    private LocalDateTime createdAt = LocalDateTime.now();

    public LedgerEntry(String journal, String account, BigDecimal amount) {
        this.journal = journal;
        this.account = account;
        this.amount = amount;
    }
}
