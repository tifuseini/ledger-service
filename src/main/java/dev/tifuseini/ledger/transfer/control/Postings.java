package dev.tifuseini.ledger.transfer.control;

import dev.tifuseini.ledger.accounts.entity.Account;
import dev.tifuseini.ledger.ids.control.IdGenerator;
import dev.tifuseini.ledger.transfer.entity.Transfer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class Postings {

    private final TransferRepository transferRepository;
    private final IdGenerator idGenerator;

    public Postings(TransferRepository transferRepository, IdGenerator idGenerator) {
        this.transferRepository = transferRepository;
        this.idGenerator = idGenerator;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Transfer post(Account from, Account to, BigDecimal amount) {
        Transfer transfer = new Transfer(idGenerator::next, from.getCurrency(), amount, from.getId(), to.getId());
        from.post(amount.negate());
        to.post(amount);
        return transferRepository.save(transfer);
    }
}
