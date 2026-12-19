package dev.tifuseini.ledger.transfer.boundary;

import dev.tifuseini.ledger.accounts.boundary.AccountNotFoundException;
import dev.tifuseini.ledger.accounts.control.AccountRepository;
import dev.tifuseini.ledger.accounts.entity.Account;
import dev.tifuseini.ledger.accounts.entity.AccountType;
import dev.tifuseini.ledger.transfer.control.Postings;
import dev.tifuseini.ledger.transfer.control.TransferRepository;
import dev.tifuseini.ledger.transfer.entity.Transfer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final Postings postings;

    public TransferService(AccountRepository accountRepository, TransferRepository transferRepository, Postings postings) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
        this.postings = postings;
    }

    @Transactional
    public Transfer transfer(UUID fromAccountId, UUID toAccountId, BigDecimal amount, String currencyCode) {
        if (fromAccountId.equals(toAccountId)) {
            throw new InvalidTransferException("cannot transfer to the same account");
        }
        Account from = customerAccount(fromAccountId);
        Account to = customerAccount(toAccountId);
        checkCurrency(from, currencyCode);
        checkCurrency(to, currencyCode);
        checkAmount(amount, from);
        return postings.post(from, to, amount);
    }

    @Transactional
    public Transfer deposit(UUID accountId, BigDecimal amount, String currencyCode) {
        Account to = customerAccount(accountId);
        checkCurrency(to, currencyCode);
        checkAmount(amount, to);
        Account settlement = accountRepository.findByTypeAndCurrency(AccountType.SETTLEMENT, to.getCurrency())
                .orElseThrow(() -> new IllegalStateException("no settlement account for " + to.getCurrency()));

        return postings.post(settlement, to, amount);
    }

    @Transactional(readOnly = true)
    public Transfer get(UUID id) {
        return transferRepository.findWithEntriesById(id).orElseThrow(() -> new TransferNotFoundException(id));
    }

    private Account customerAccount(UUID id) {
        Account account = accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
        // settlement accounts only move money through deposits, never through customer transfers
        if (account.getType() != AccountType.CUSTOMER) {
            throw new InvalidTransferException("account " + id + " is not a customer account");
        }
        return account;
    }

    private static void checkCurrency(Account account, String currencyCode) {
        if (!account.getCurrency().getCurrencyCode().equals(currencyCode)) {
            throw new InvalidTransferException("account " + account.getId() + " is not in " + currencyCode);
        }
    }

    private static void checkAmount(BigDecimal amount, Account account) {
        if (amount.signum() <= 0) {
            throw new InvalidTransferException("amount must be positive");
        }
        // reject, never round: 10.005 GHS is a client bug, not something to fix silently
        if (amount.stripTrailingZeros().scale() > account.getCurrency().getDefaultFractionDigits()) {
            throw new InvalidTransferException("amount " + amount.toPlainString() + " has more decimals than "
                    + account.getCurrency() + " allows");
        }
    }
}
