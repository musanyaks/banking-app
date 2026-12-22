package com.banking.controller;

import com.banking.dto.request.DepositRequest;
import com.banking.dto.response.ApiResponse;
import com.banking.entity.MpesaPayment;
import com.banking.exception.TransactionException;
import com.banking.repository.*;
import com.banking.service.TransactionService;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Safaricom Daraja SANDBOX STK push. */
@RestController
@RequiredArgsConstructor
public class MpesaController {
    private static final String SHORTCODE = "174379"; // public sandbox paybill
    private final RestClient http = RestClient.create("https://sandbox.safaricom.co.ke");
    private final AccountRepository accounts;
    private final MpesaPaymentRepository payments;
    private final TransactionService transactions;

    @Value("${MPESA_KEY:}") private String key;
    @Value("${MPESA_SECRET:}") private String secret;
    @Value("${MPESA_PASSKEY:}") private String passkey;
    @Value("${MPESA_CALLBACK_URL:}") private String callbackUrl;
    @Value("${MPESA_CALLBACK_TOKEN:}") private String callbackToken;

    @PostMapping("/api/mpesa/topup")
    public ApiResponse<Void> topup(@AuthenticationPrincipal UserDetails me, @RequestBody Map<String, String> body) {
        if (key.isBlank() || secret.isBlank() || passkey.isBlank() || callbackUrl.isBlank() || callbackToken.isBlank())
            throw new TransactionException("M-Pesa is not configured");
        String number = body.getOrDefault("accountNumber", "");
        String phone = body.getOrDefault("phone", "");
        String amount = body.getOrDefault("amount", "");
        if (!accounts.existsByAccountNumberAndUserUsername(number, me.getUsername()))
            throw new TransactionException("Account not found");
        var account = accounts.findByAccountNumber(number).orElseThrow();
        if (!"KES".equals(account.getCurrency()) || !"ACTIVE".equals(account.getStatus().name()))
            throw new TransactionException("Choose an active KES account");
        if (!phone.matches("254[17]\\d{8}")) throw new TransactionException("Phone must look like 2547XXXXXXXX");
        if (!amount.matches("[1-9]\\d{0,4}")) throw new TransactionException("Enter whole shillings, 1 to 99999");

        JsonNode auth = http.get().uri("/oauth/v1/generate?grant_type=client_credentials")
            .headers(h -> h.setBasicAuth(key, secret)).retrieve().body(JsonNode.class);
        String time = LocalDateTime.now(ZoneId.of("Africa/Nairobi")).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        var request = new HashMap<String, Object>(Map.of(
            "BusinessShortCode", SHORTCODE, "Timestamp", time,
            "Password", Base64.getEncoder().encodeToString((SHORTCODE + passkey + time).getBytes()),
            "TransactionType", "CustomerPayBillOnline", "Amount", amount,
            "PartyA", phone, "PartyB", SHORTCODE, "PhoneNumber", phone,
            "CallBackURL", callbackUrl + "/api/public/mpesa/" + callbackToken));
        request.put("AccountReference", "TopUp");
        request.put("TransactionDesc", "TopUp");
        JsonNode res = http.post().uri("/mpesa/stkpush/v1/processrequest")
            .headers(h -> h.setBearerAuth(auth.path("access_token").asText()))
            .body(request).retrieve().body(JsonNode.class);
        if (res == null || !"0".equals(res.path("ResponseCode").asText()))
            throw new TransactionException("M-Pesa rejected the request");

        var payment = new MpesaPayment();
        payment.setCheckoutRequestId(res.path("CheckoutRequestID").asText());
        payment.setAccountNumber(number);
        payment.setAmount(new BigDecimal(amount));
        payments.save(payment);
        return ApiResponse.success(null, "Request sent");
    }

    @PostMapping("/api/public/mpesa/{token}")
    @Transactional
    public Map<String, Object> callback(@PathVariable String token, @RequestBody JsonNode body) {
        if (callbackToken.isBlank() || !callbackToken.equals(token)) throw new TransactionException("Not allowed");
        JsonNode result = body.path("Body").path("stkCallback");
        payments.findByCheckoutRequestId(result.path("CheckoutRequestID").asText())
            .filter(p -> "PENDING".equals(p.getResult()))  // credit only once
            .ifPresent(p -> {
                if (result.path("ResultCode").asInt(-1) == 0) {
                    var deposit = new DepositRequest();
                    deposit.setAccountNumber(p.getAccountNumber());
                    deposit.setAmount(p.getAmount()); // our amount, not the caller's
                    deposit.setDescription("M-Pesa top-up (sandbox)");
                    transactions.deposit(deposit);
                    p.setResult("PAID");
                } else p.setResult("FAILED");
            });
        return Map.of("ResultCode", 0, "ResultDesc", "Accepted");
    }
}
