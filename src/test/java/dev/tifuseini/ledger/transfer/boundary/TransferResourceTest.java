package dev.tifuseini.ledger.transfer.boundary;

import dev.tifuseini.ledger.Reconciliation;
import dev.tifuseini.ledger.TestcontainersConfiguration;
import dev.tifuseini.ledger.accounts.boundary.AccountService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class TransferResourceTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    AccountService accountService;

    @Autowired
    TransferService transferService;

    @Autowired
    JdbcTemplate jdbc;

    @AfterEach
    void ledgerStillBalances() {
        Reconciliation.assertLedgerBalances(jdbc);
    }

    @Test
    void depositCreditsTheAccount() throws Exception {
        UUID account = openGhs();

        deposit(account, "100.00", key())
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.amount").value("100.00"))
                .andExpect(jsonPath("$.entries.length()").value(2));

        assertThat(balance(account)).isEqualByComparingTo("100.00");
    }

    @Test
    void transferMovesMoneyBetweenAccounts() throws Exception {
        UUID from = openGhsWith("100.00");
        UUID to = openGhs();

        transfer(from, to, "30.50", key()).andExpect(status().isCreated());

        assertThat(balance(from)).isEqualByComparingTo("69.50");
        assertThat(balance(to)).isEqualByComparingTo("30.50");
    }

    @Test
    void insufficientFundsIsRejected() throws Exception {
        UUID from = openGhsWith("10.00");
        UUID to = openGhs();

        transfer(from, to, "10.01", key()).andExpect(status().isUnprocessableContent());

        assertThat(balance(from)).isEqualByComparingTo("10.00");
    }

    @Test
    void tooManyDecimalsIsRejected() throws Exception {
        UUID from = openGhsWith("10.00");

        transfer(from, openGhs(), "1.005", key()).andExpect(status().isUnprocessableContent());
    }

    @Test
    void unknownAccountIsNotFound() throws Exception {
        transfer(openGhsWith("10.00"), UUID.randomUUID(), "1.00", key()).andExpect(status().isNotFound());
    }

    @Test
    void malformedAmountIsBadRequest() throws Exception {
        transfer(openGhs(), openGhs(), "abc", key()).andExpect(status().isBadRequest());
    }

    @Test
    void missingIdempotencyKeyIsBadRequest() throws Exception {
        mvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(openGhs(), openGhs(), "1.00")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void retryWithSameKeyReplaysInsteadOfPostingAgain() throws Exception {
        UUID from = openGhsWith("100.00");
        UUID to = openGhs();
        String key = key();

        String first = transfer(from, to, "30.00", key).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String retry = transfer(from, to, "30.00", key).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertThat(retry).isEqualTo(first);
        assertThat(balance(from)).isEqualByComparingTo("70.00");
    }

    @Test
    void sameKeyWithDifferentAmountIsRejected() throws Exception {
        UUID from = openGhsWith("100.00");
        UUID to = openGhs();
        String key = key();

        transfer(from, to, "30.00", key).andExpect(status().isCreated());
        transfer(from, to, "50.00", key).andExpect(status().isUnprocessableContent());

        assertThat(balance(from)).isEqualByComparingTo("70.00");
    }

    private ResultActions transfer(UUID from, UUID to, String amount, String key) throws Exception {
        return mvc.perform(post("/transfers")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", key)
                .content(transferJson(from, to, amount)));
    }

    private ResultActions deposit(UUID account, String amount, String key) throws Exception {
        return mvc.perform(post("/accounts/{id}/deposits", account)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", key)
                .content("""
                        {"amount": "%s", "currency": "GHS"}
                        """.formatted(amount)));
    }

    private static String transferJson(UUID from, UUID to, String amount) {
        return """
                {"fromAccountId": "%s", "toAccountId": "%s", "amount": "%s", "currency": "GHS"}
                """.formatted(from, to, amount);
    }

    private UUID openGhs() {
        return accountService.open("GHS").getId();
    }

    private UUID openGhsWith(String amount) {
        UUID account = openGhs();
        transferService.deposit(key(), account, new BigDecimal(amount), "GHS");
        return account;
    }

    private BigDecimal balance(UUID account) {
        return accountService.get(account).getBalance();
    }

    private static String key() {
        return UUID.randomUUID().toString();
    }
}
