package com.banking.repository;

import com.banking.entity.MpesaPayment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface MpesaPaymentRepository extends JpaRepository<MpesaPayment, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MpesaPayment> findByCheckoutRequestId(String checkoutRequestId);
}
