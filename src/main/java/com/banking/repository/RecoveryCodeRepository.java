package com.banking.repository;

import com.banking.entity.RecoveryCode;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

public interface RecoveryCodeRepository extends JpaRepository<RecoveryCode, Long> {
    // returns 1 only for the first use of a code
    @Transactional
    @Modifying
    @Query("DELETE FROM RecoveryCode c WHERE c.username = ?1 AND c.hash = ?2")
    int use(String username, String hash);

    @Transactional
    void deleteByUsername(String username);
}
