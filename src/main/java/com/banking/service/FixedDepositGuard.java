package com.banking.service;

import com.banking.entity.*;
import com.banking.exception.AccountException;
import com.banking.repository.FixedTermRepository;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.*;
import org.springframework.stereotype.Component;
import java.time.LocalDate;

/**
 * Stops money leaving a fixed deposit before maturity. Every money movement saves a Transaction,
 * so checking here covers transfers, teller withdrawals, payments, goals and repayments.
 * Throwing rolls the whole operation back.
 */
@Aspect
@Component
@RequiredArgsConstructor
public class FixedDepositGuard {
    private final FixedTermRepository terms;

    public boolean locked(Account account) {
        if (account.getAccountType() != Account.AccountType.FIXED_DEPOSIT) return false;
        return terms.findById(account.getAccountNumber())
            .map(t -> !"RELEASED".equals(t.getStatus()) && LocalDate.now().isBefore(t.getMaturity()))
            .orElse(true); // no term chosen yet
    }

    @Before("target(com.banking.repository.TransactionRepository) && execution(* save(..)) && args(entry)")
    public void check(Object entry) {
        Transaction t = (Transaction) entry;
        boolean out = t.getTransactionType() == Transaction.TransactionType.WITHDRAWAL || t.getAmount().signum() < 0;
        // approved reversals correct mistakes, so they are allowed
        boolean reversal = String.valueOf(t.getDescription()).startsWith("Reversal of ");
        if (out && !reversal && locked(t.getAccount()))
            throw new AccountException("Fixed deposit is locked until maturity or a bank manager authorises release");
    }
}
