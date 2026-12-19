package dev.tifuseini.ledger;

import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

public final class Reconciliation {

    private Reconciliation() {
    }

    public static void assertLedgerBalances(JdbcTemplate jdbc) {
        assertThat(jdbc.queryForList("""
                SELECT t.id FROM transfers t JOIN entries e ON e.transfer_id = t.id
                GROUP BY t.id HAVING SUM(e.amount) <> 0
                """)).as("transfers whose entries don't sum to zero").isEmpty();

        assertThat(jdbc.queryForList("""
                SELECT currency FROM accounts GROUP BY currency HAVING SUM(balance) <> 0
                """)).as("currencies whose trial balance isn't zero").isEmpty();

        assertThat(jdbc.queryForList("""
                SELECT a.id FROM accounts a LEFT JOIN entries e ON e.account_id = a.id
                GROUP BY a.id, a.balance HAVING a.balance <> COALESCE(SUM(e.amount), 0)
                """)).as("accounts whose balance drifted from their entries").isEmpty();
    }
}
