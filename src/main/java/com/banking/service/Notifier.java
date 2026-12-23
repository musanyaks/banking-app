package com.banking.service;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.*;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates in-app notifications after things happen. */
@Aspect
@Component
@RequiredArgsConstructor
public class Notifier {
    private final NotificationRepository notifications;
    private final AccountRepository accounts;

    @AfterReturning(pointcut = "target(com.banking.repository.TransactionRepository) && execution(* save(..))",
        returning = "saved")
    public void money(Object saved) {
        Transaction t = (Transaction) saved;
        boolean out = t.getTransactionType() == Transaction.TransactionType.WITHDRAWAL || t.getAmount().signum() < 0;
        send(t.getAccount().getUser().getUsername(), (out ? "Money out: " : "Money in: ")
            + t.getAccount().getCurrency() + " " + t.getAmount().abs() + " on " + t.getAccount().getAccountNumber());
    }

    @AfterReturning(pointcut = "execution(* com.banking.controller.LoanController.apply(..))")
    public void loanApplied() { send("STAFF", "New loan application"); }

    @AfterReturning(pointcut = "execution(* com.banking.controller.LoanController.decide(..))", returning = "response")
    public void loanDecided(ApiResponse<Loan> response) {
        Loan loan = response.getData();
        send(loan.getOwner(), "Your loan was " + ("ACTIVE".equals(loan.getStatus()) ? "approved" : "rejected"));
    }

    @AfterReturning(pointcut = "execution(* com.banking.controller.ReversalController.request(..))")
    public void reversalRequested() { send("STAFF", "A reversal is waiting for approval"); }

    @AfterReturning(pointcut = "execution(* com.banking.controller.ReversalController.decide(..))")
    public void reversalDecided() { send("STAFF", "A reversal request was decided"); }

    @AfterReturning(pointcut = "execution(* com.banking.service.AccountService.updateAccountStatus(..))")
    @Transactional
    public void accountStatus(JoinPoint call) {
        accounts.findByAccountNumber(String.valueOf(call.getArgs()[0])).ifPresent(a ->
            send(a.getUser().getUsername(), "Account " + a.getAccountNumber() + " is now " + a.getStatus()));
    }

    @AfterReturning("execution(* com.banking.controller.ProfileController.password(..)) || "
        + "execution(* com.banking.controller.TwoFactorController.toggle(..))")
    public void security() {
        send(SecurityContextHolder.getContext().getAuthentication().getName(),
            "Your security settings changed. Contact the bank if this was not you.");
    }

    private void send(String recipient, String message) {
        notifications.save(new Notification(recipient, message));
    }
}
