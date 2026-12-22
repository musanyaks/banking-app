package com.banking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "mpesa_payments")
@Getter @Setter @NoArgsConstructor
public class MpesaPayment {
    @Id
    private String checkoutRequestId;
    private String accountNumber;
    private BigDecimal amount;
    private String result = "PENDING";
}
