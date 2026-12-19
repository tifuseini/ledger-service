package dev.tifuseini.ledger.ids.control;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.UUID;

@Component
public class IdGenerator {

    private final SecureRandom random = new SecureRandom();

    public UUID next() {
        long millis = System.currentTimeMillis();
        long mostSigBits = (millis << 16) | 0x7000L | (random.nextInt() & 0x0FFFL);
        long leastSigBits = (random.nextLong() & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;
        return new UUID(mostSigBits, leastSigBits);
    }
}
