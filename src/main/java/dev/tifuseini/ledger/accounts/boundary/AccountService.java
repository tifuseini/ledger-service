package dev.tifuseini.ledger.accounts.boundary;

import dev.tifuseini.ledger.accounts.control.AccountRepository;
import dev.tifuseini.ledger.accounts.entity.Account;
import dev.tifuseini.ledger.accounts.entity.AccountType;
import dev.tifuseini.ledger.ids.control.IdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Currency;
import java.util.Set;
import java.util.UUID;

@Service
public class AccountService {

    private static final Set<String> SUPPORTED_CURRENCIES = Set.of("GHS", "USD", "EUR");

    private final AccountRepository accountRepository;

    private final IdGenerator idGenerator;

    public AccountService(AccountRepository accountRepository, IdGenerator idGenerator) {
        this.accountRepository = accountRepository;
        this.idGenerator = idGenerator;
    }

    @Transactional
    public Account open(String currencyCode) {
        if (!SUPPORTED_CURRENCIES.contains(currencyCode)) {
            throw new UnsupportedCurrencyException(currencyCode);
        }
        final Account account = new Account(
                idGenerator.next(),
                Currency.getInstance(currencyCode),
                AccountType.CUSTOMER);
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public Account get(UUID id) {
        return accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
