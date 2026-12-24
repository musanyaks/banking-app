package com.banking.controller;

import com.banking.dto.response.ApiResponse;
import com.banking.entity.*;
import com.banking.exception.AccountException;
import com.banking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.*;

@RestController
@RequiredArgsConstructor
@Transactional
public class CardController {
    private final CardRepository cards;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    @GetMapping("/api/cards")
    public ApiResponse<List<Card>> mine(@AuthenticationPrincipal UserDetails me) {
        return ApiResponse.success(cards.findByOwner(me.getUsername()), "OK");
    }

    @PostMapping("/api/cards")
    public ApiResponse<Card> create(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        String number = body.getOrDefault("accountNumber", "");
        if (!accounts.existsByAccountNumberAndUserUsername(number, me.getUsername()))
            throw new AccountException("Account not found");
        if (cards.findByOwner(me.getUsername()).size() >= 3) throw new AccountException("Three cards at most");
        Card card = new Card();
        card.setOwner(me.getUsername());
        card.setAccountNumber(number);
        card.setMasked("**** **** **** " + (1000 + new SecureRandom().nextInt(9000)));
        card.setPurchaseLimit(money(body.get("limit")));
        return ApiResponse.success(cards.save(card), "Card created");
    }

    @PostMapping("/api/cards/{id}/freeze")
    public ApiResponse<Card> freeze(@AuthenticationPrincipal UserDetails me, @PathVariable Long id) {
        Card card = own(id, me);
        card.setFrozen(!card.isFrozen());
        return ApiResponse.success(card, "Card updated");
    }

    /** A pretend purchase. The path lets duplicate-payment protection apply. */
    @PostMapping("/api/transactions/card")
    public ApiResponse<Void> purchase(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        Card card = own(Long.valueOf(body.getOrDefault("cardId", "0")), me);
        BigDecimal amount = money(body.get("amount"));
        String shop = body.getOrDefault("merchant", "").trim();
        if (shop.isEmpty() || shop.length() > 60) throw new AccountException("Enter a shop name");
        if (card.isFrozen()) throw new AccountException("Card is frozen");
        if (amount.compareTo(card.getPurchaseLimit()) > 0) throw new AccountException("Above the card limit");
        Account a = accounts.findByAccountNumberForUpdate(card.getAccountNumber()).orElseThrow();
        if (a.getStatus() != Account.AccountStatus.ACTIVE) throw new AccountException("Account is not active");
        if (amount.compareTo(a.getAvailableBalance()) > 0) throw new AccountException("Insufficient funds");
        a.setBalance(a.getBalance().subtract(amount));
        a.setAvailableBalance(a.getAvailableBalance().subtract(amount));
        transactions.save(Transaction.builder()
            .transactionReference("TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 15).toUpperCase())
            .account(a).transactionType(Transaction.TransactionType.PAYMENT)
            .status(Transaction.TransactionStatus.COMPLETED).amount(amount.negate()).balanceAfter(a.getBalance())
            .description("Card **** " + card.getMasked().substring(15) + " at " + shop + " (simulated)").build());
        return ApiResponse.success(null, "Purchase approved");
    }

    private Card own(Long id, UserDetails me) {
        return cards.findByIdAndOwner(id, me.getUsername()).orElseThrow(() -> new AccountException("Card not found"));
    }

    private BigDecimal money(String text) {
        if (text == null || !text.matches("\\d{1,6}(\\.\\d{1,2})?") || new BigDecimal(text).signum() == 0)
            throw new AccountException("Invalid amount");
        return new BigDecimal(text);
    }
}
