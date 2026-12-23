package com.banking.repository;

import com.banking.entity.LedgerEntry;
import org.springframework.data.jpa.repository.*;
import java.util.List;

public interface LedgerRepository extends JpaRepository<LedgerEntry, Long> {
    // accounts whose stored balance differs from the sum of their ledger lines
    @Query("SELECT a.accountNumber FROM Account a WHERE a.balance <> " +
        "(SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntry l WHERE l.account = a.accountNumber)")
    List<String> mismatches();
}
