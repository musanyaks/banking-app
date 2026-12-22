package com.banking.repository;

import com.banking.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // transfers out are stored as negative amounts
    @Query("SELECT COALESCE(-SUM(t.amount), 0) FROM Transaction t WHERE t.account.user.id = :userId " +
        "AND t.account.currency = :currency AND t.amount < 0 AND t.createdAt >= :since " +
        "AND t.recipientAccount NOT IN (SELECT o.accountNumber FROM Account o WHERE o.user.id = :userId)")
    java.math.BigDecimal sentSince(@Param("userId") Long userId, @Param("currency") String currency,
        @Param("since") LocalDateTime since);

    Optional<Transaction> findByTransactionReference(String reference);

    Page<Transaction> findByAccountId(Long accountId, Pageable pageable);

    List<Transaction> findByAccountIdAndCreatedAtBetween(
        Long accountId, 
        LocalDateTime startDate, 
        LocalDateTime endDate
    );

    @Query("SELECT t FROM Transaction t WHERE t.account.user.id = :userId")
    Page<Transaction> findByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.account.id = :accountId AND t.status = :status")
    Long countByAccountIdAndStatus(@Param("accountId") Long accountId, @Param("status") Transaction.TransactionStatus status);
}
