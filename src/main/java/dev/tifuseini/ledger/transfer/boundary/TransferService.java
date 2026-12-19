package dev.tifuseini.ledger.transfer.boundary;

import dev.tifuseini.ledger.accounts.boundary.AccountNotFoundException;
import dev.tifuseini.ledger.accounts.control.AccountRepository;
import dev.tifuseini.ledger.accounts.entity.Account;
import dev.tifuseini.ledger.accounts.entity.AccountType;
import dev.tifuseini.ledger.transfer.control.IdempotencyKeyRepository;
import dev.tifuseini.ledger.transfer.control.Postings;
import dev.tifuseini.ledger.transfer.control.TransferRepository;
import dev.tifuseini.ledger.transfer.entity.IdempotencyKey;
import dev.tifuseini.ledger.transfer.entity.Transfer;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final Postings postings;

    public TransferService(AccountRepository accountRepository,
                           TransferRepository transferRepository,
                           IdempotencyKeyRepository idempotencyKeyRepository,
                           Postings postings) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.postings = postings;
    }

    @Transactional
    public Transfer transfer(String idempotencyKey, UUID fromAccountId, UUID toAccountId, BigDecimal amount,
            String currencyCode) {
        String fingerprint = "transfer:" + fromAccountId + ":" + toAccountId + ":" + plain(amount) + ":" + currencyCode;
        Optional<Transfer> previous = replay(idempotencyKey, fingerprint);
        if (previous.isPresent()) {
            return previous.get();
        }
        if (fromAccountId.equals(toAccountId)) {
            throw new InvalidTransferException("cannot transfer to the same account");
        }
        Account from;
        Account to;
        // always lock the smaller id first -> A to B and B to A at the same time can't deadlock
        if (fromAccountId.compareTo(toAccountId) < 0) {
            from = customerAccount(fromAccountId);
            to = customerAccount(toAccountId);
        } else {
            to = customerAccount(toAccountId);
            from = customerAccount(fromAccountId);
        }
        checkCurrency(from, currencyCode);
        checkCurrency(to, currencyCode);
        checkAmount(amount, from);
        Transfer transfer = postings.post(from, to, amount);
        remember(idempotencyKey, fingerprint, transfer);
        return transfer;
    }

    @Transactional
    public Transfer deposit(String idempotencyKey, UUID accountId, BigDecimal amount, String currencyCode) {
        String fingerprint = "deposit:" + accountId + ":" + plain(amount) + ":" + currencyCode;
        Optional<Transfer> previous = replay(idempotencyKey, fingerprint);
        if (previous.isPresent()) {
            return previous.get();
        }
        Account to = customerAccount(accountId);
        checkCurrency(to, currencyCode);
        checkAmount(amount, to);
        // settlement is locked last, after the customer -> no lock cycle with transfers or other deposits
        Account settlement = accountRepository.findLockedByTypeAndCurrency(AccountType.SETTLEMENT, to.getCurrency())
                .orElseThrow(() -> new IllegalStateException("no settlement account for " + to.getCurrency()));
        Transfer transfer = postings.post(settlement, to, amount);
        remember(idempotencyKey, fingerprint, transfer);
        return transfer;
    }

    @Transactional(readOnly = true)
    public Transfer get(UUID id) {
        return transferRepository.findWithEntriesById(id).orElseThrow(() -> new TransferNotFoundException(id));
    }

    private Optional<Transfer> replay(String idempotencyKey, String fingerprint) {
        return idempotencyKeyRepository.findById(idempotencyKey).map(saved -> {
            if (!saved.getFingerprint().equals(fingerprint)) {
                throw new IdempotencyKeyReusedException(idempotencyKey);
            }
            // the foreign key guarantees the transfer exists
            return transferRepository.findWithEntriesById(saved.getTransferId()).orElseThrow();
        });
    }

    private void remember(String idempotencyKey, String fingerprint, Transfer transfer) {
        // flush the postings first so a failure below can only come from the key insert
        transferRepository.flush();
        try {
            idempotencyKeyRepository.saveAndFlush(new IdempotencyKey(idempotencyKey, fingerprint, transfer.getId()));
        } catch (DataIntegrityViolationException e) {
            // a concurrent request with the same key committed first -> this transaction rolls back, money moves once
            throw new IdempotencyKeyConflictException(idempotencyKey);
        }
    }

    // 30.5 and 30.50 are the same money -> same fingerprint
    private static String plain(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }

    private Account customerAccount(UUID id) {
        Account account = accountRepository.findLockedById(id).orElseThrow(() -> new AccountNotFoundException(id));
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
