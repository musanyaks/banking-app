package com.banking.repository;

import com.banking.entity.MpesaPayment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface MpesaPaymentRepository extends JpaRepository<MpesaPayment, String> {
    // ids only, so the locked read below always loads fresh state
    @Query("SELECT p.checkoutRequestId FROM MpesaPayment p, Account a WHERE p.accountNumber = a.accountNumber " +
        "AND p.result = 'PENDING' AND a.user.username = ?1")
    java.util.List<String> pendingIds(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MpesaPayment> findByCheckoutRequestId(String checkoutRequestId);
}
