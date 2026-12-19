package dev.tifuseini.ledger.accounts.control;

import dev.tifuseini.ledger.accounts.entity.Account;
import dev.tifuseini.ledger.accounts.entity.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Currency;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    Optional<Account> findByTypeAndCurrency(AccountType accountType, Currency currency);
}
