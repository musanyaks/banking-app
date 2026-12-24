package com.banking;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.util.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:bank;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "app.jwt.secret=test-only-secret-test-only-secret-test-only-secret-test-only-secret",
    "BANK_ADMIN_PASSWORD=Admin@Test1"})
@AutoConfigureMockMvc
class MoneyFlowTest {
    @Autowired MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    private JsonNode call(MockHttpServletRequestBuilder request, String token, Object body, int expected) throws Exception {
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        var response = mvc.perform(request).andReturn().getResponse();
        assertEquals(expected / 100, response.getStatus() / 100, response.getContentAsString());
        return json.readTree(response.getContentAsString());
    }

    private String login(String user, String password) throws Exception {
        return call(post("/api/auth/login"), null, Map.of("username", user, "password", password), 200)
            .path("token").asText();
    }

    private String customer() throws Exception {
        String name = "u" + UUID.randomUUID().toString().substring(0, 8);
        call(post("/api/auth/register"), null, Map.of("username", name, "email", name + "@example.com",
            "password", "Customer@2026", "firstName", "Test", "lastName", "User",
            "phoneNumber", "+254712345678"), 200);
        return login(name, "Customer@2026");
    }

    private String account(String token) throws Exception {
        return call(post("/api/accounts"), token, Map.of("accountType", "SAVINGS", "currency", "KES"), 200)
            .path("data").path("accountNumber").asText();
    }

    private String funded(String token, int amount) throws Exception {
        String number = account(token);
        call(post("/api/transactions/deposit"), login("bankadmin", "Admin@Test1"),
            Map.of("accountNumber", number, "amount", amount), 200);
        return number;
    }

    private double balance(String token, String number) throws Exception {
        return call(get("/api/accounts/" + number), token, null, 200).path("data").path("balance").asDouble();
    }

    @Test
    void ledgerMatchesBalancesAfterATransfer() throws Exception {
        String a = customer(), b = customer();
        String from = funded(a, 500), to = account(b);
        call(post("/api/transactions/transfer"), a,
            Map.of("fromAccountNumber", from, "toAccountNumber", to, "amount", 120), 200);
        assertEquals(0, call(get("/api/bank/ledger/mismatches"), login("bankadmin", "Admin@Test1"), null, 200)
            .path("data").size());
    }

    @Test
    void staffCannotApproveLoansOrManageUsers() throws Exception {
        String admin = login("bankadmin", "Admin@Test1");
        call(post("/api/bank/users"), admin, Map.of("username", "teller1", "email", "teller1@example.com",
            "password", "Teller@2026", "firstName", "Tina", "lastName", "Teller",
            "phoneNumber", "+254712345678", "role", "ROLE_STAFF"), 200);
        String teller = login("teller1", "Teller@2026");
        call(get("/api/bank/customers"), teller, null, 200);
        call(get("/api/bank/users"), teller, null, 400);
        call(put("/api/bank/loans/1?approve=true"), teller, null, 400);
    }

    @Test
    void recoveryCodeResetsPasswordOnlyOnce() throws Exception {
        String token = customer();
        String name = call(get("/api/me"), token, null, 200).path("data").path("username").asText();
        String code = call(post("/api/me/recovery-codes"), token, Map.of("password", "Customer@2026"), 200)
            .path("data").get(0).asText();
        var body = Map.of("username", name, "code", code, "newPassword", "Changed@2026");
        call(post("/api/auth/reset"), null, body, 200);
        call(post("/api/auth/reset"), null, body, 400);
        login(name, "Changed@2026");
    }

    @Test
    void unverifiedCustomersHaveALowerLimit() throws Exception {
        String a = customer(), from = funded(a, 30000), to = account(customer());
        var body = Map.of("fromAccountNumber", from, "toAccountNumber", to, "amount", 25000);
        call(post("/api/transactions/transfer"), a, body, 400);
        call(post("/api/kyc"), a, Map.of("fullName", "Test User", "idNumber", "TEST1234"), 200);
        String name = call(get("/api/me"), a, null, 200).path("data").path("username").asText();
        call(put("/api/bank/kyc/" + name + "?approve=true"), login("bankadmin", "Admin@Test1"), null, 200);
        call(post("/api/transactions/transfer"), a, body, 200);
    }

    @Test
    void frozenCardCannotSpend() throws Exception {
        String a = customer(), from = funded(a, 500);
        long id = call(post("/api/cards"), a, Map.of("accountNumber", from, "limit", "200"), 200)
            .path("data").path("id").asLong();
        var buy = Map.of("cardId", "" + id, "merchant", "Test Shop", "amount", "100");
        call(post("/api/transactions/card"), a, buy, 200);
        call(post("/api/cards/" + id + "/freeze"), a, null, 200);
        call(post("/api/transactions/card"), a, buy, 400);
        assertEquals(400, balance(a, from));
    }

    @Test
    void fixedDepositNeedsManagerReleaseBeforeWithdrawal() throws Exception {
        String a = customer(), from = funded(a, 1000), admin = login("bankadmin", "Admin@Test1");
        String fixed = call(post("/api/accounts"), a, Map.of("accountType", "FIXED_DEPOSIT", "currency", "KES"), 200)
            .path("data").path("accountNumber").asText();
        call(post("/api/transactions/transfer"), a,
            Map.of("fromAccountNumber", from, "toAccountNumber", fixed, "amount", 500), 200);
        call(post("/api/fixed/" + fixed + "/term"), a, Map.of("months", "6"), 200);
        var out = Map.of("accountNumber", fixed, "amount", 100);
        call(post("/api/transactions/withdraw"), admin, out, 400);
        assertEquals(500, balance(a, fixed));
        call(post("/api/fixed/" + fixed + "/request"), a, Map.of("reason", "School fees"), 200);
        call(put("/api/bank/fixed/" + fixed + "?approve=true"), admin, null, 200);
        call(post("/api/transactions/withdraw"), admin, out, 200);
        assertEquals(400, balance(a, fixed));
    }

    @Test
    void transfersAreOwnerOnlyAndNotRepeated() throws Exception {
        String a = customer(), b = customer();
        String from = funded(a, 1000), to = account(b);
        var body = Map.of("fromAccountNumber", from, "toAccountNumber", to, "amount", 200);
        call(post("/api/transactions/transfer"), b, body, 400);
        call(post("/api/transactions/transfer").header("Idempotency-Key", "k1"), a, body, 200);
        call(post("/api/transactions/transfer").header("Idempotency-Key", "k1"), a, body, 409);
        assertEquals(800, balance(a, from));
        assertEquals(200, balance(b, to));
    }

    @Test
    void goalMoneyMovesToItsOwnAccountAndIsLocked() throws Exception {
        String a = customer(), from = funded(a, 1000);
        var goal = call(post("/api/goals"), a, Map.of("name", "Laptop", "target", "900", "accountNumber", from), 200).path("data");
        call(post("/api/goals/" + goal.path("id").asLong() + "/move"), a, Map.of("amount", "300"), 200);
        String own = goal.path("goalAccountNumber").asText();
        assertEquals(700, balance(a, from));
        assertEquals(300, balance(a, own));
        call(post("/api/transactions/transfer"), a,
            Map.of("fromAccountNumber", own, "toAccountNumber", from, "amount", 100), 400);
    }

    @Test
    void loanIsApprovedByStaffOnlyAndRepaid() throws Exception {
        String a = customer(), number = account(a);
        long id = call(post("/api/loans"), a, Map.of("accountNumber", number, "amount", "1000"), 200)
            .path("data").path("id").asLong();
        call(put("/api/bank/loans/" + id + "?approve=true"), a, null, 400);
        call(put("/api/bank/loans/" + id + "?approve=true"), login("bankadmin", "Admin@Test1"), null, 200);
        assertEquals(1000, balance(a, number));
        call(post("/api/transactions/loan-repay"), a, Map.of("loanId", "" + id, "amount", "400"), 200);
        assertEquals(600, balance(a, number));
    }
}
