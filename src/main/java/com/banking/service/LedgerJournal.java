package com.banking.service;

import com.banking.entity.*;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
import java.math.BigDecimal;

/** Writes two balancing ledger lines in the same database transaction as every new Transaction. */
@Aspect
@Component
@RequiredArgsConstructor
public class LedgerJournal implements CommandLineRunner {
    private static final String CLEARING = "BANK_CLEARING";
    private final LedgerRepository ledger;
    private final AccountRepository accounts;

    @AfterReturning(pointcut = "target(com.banking.repository.TransactionRepository) && execution(* save(..))",
        returning = "saved")
    @Transactional(propagation = Propagation.MANDATORY)
    public void journal(Object saved) {
        Transaction t = (Transaction) saved;
        BigDecimal amount = t.getTransactionType() == Transaction.TransactionType.WITHDRAWAL
            ? t.getAmount().abs().negate() : t.getAmount();
        post(t.getTransactionReference(), t.getAccount().getAccountNumber(), amount);
    }

    /** First start only: opening entries for balances that existed before the ledger. */
    @Override
    @Transactional
    public void run(String... args) {
        if (ledger.count() > 0) return;
        accounts.findAll().stream().filter(a -> a.getBalance().signum() != 0)
            .forEach(a -> post("OPENING-" + a.getAccountNumber(), a.getAccountNumber(), a.getBalance()));
    }

    private void post(String journal, String account, BigDecimal amount) {
        ledger.save(new LedgerEntry(journal, account, amount));
        ledger.save(new LedgerEntry(journal, CLEARING, amount.negate()));
    }
}
