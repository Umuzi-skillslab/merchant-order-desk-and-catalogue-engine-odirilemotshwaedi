package com.paynest.providers;

import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ProviderBTest {

    @Test
    void processSucceedsWhenProviderIsAvailable() {
        ProviderB provider = new ProviderB(true);

        Transaction transaction = new Transaction(
                new BigDecimal("500.00"),
                "FNB",
                Instant.now()
        );

        assertTrue(provider.process(transaction));
    }

    @Test
    void processFailsWhenProviderIsUnavailable() {
        ProviderB provider = new ProviderB(false);

        Transaction transaction = new Transaction(
                new BigDecimal("500.00"),
                "FNB",
                Instant.now()
        );

        assertFalse(provider.process(transaction));
    }

    @Test
    void processFailsForNullTransaction() {
        ProviderB provider = new ProviderB(true);

        assertFalse(provider.process(null));
    }
}
