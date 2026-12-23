package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;

/** Demo identity check. Only the last four characters of the ID are kept. */
@Entity
@Table(name = "kyc")
@Getter @Setter @NoArgsConstructor
public class Kyc {
    @Id
    private String username;
    private String fullName;
    private String idLast4;
    private String status = "PENDING";
}
