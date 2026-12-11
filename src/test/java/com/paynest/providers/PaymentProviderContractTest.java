
package com.paynest.providers;

import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentProviderContractTest {

    private static final Instant TEST_TIMESTAMP =
            Instant.parse("2026-12-11T10:00:00Z");

    private Transaction validTransaction() {

        return new Transaction(
                new BigDecimal("500.00"),
                "FNB",
                TEST_TIMESTAMP
        );
    }

    @Test
    void providersAreAvailableByDefault() {

        assertTrue(new ProviderA().isAvailable());
        assertTrue(new ProviderB().isAvailable());
    }

    @Test
    void availabilityCanBeChanged() {

        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();

        providerA.setAvailable(false);
        providerB.setAvailable(false);

        assertFalse(providerA.isAvailable());
        assertFalse(providerB.isAvailable());
    }

    @Test
    void providersProcessValidTransactionsWhenAvailable() {

        Transaction transaction = validTransaction();

        assertTrue(new ProviderA().process(transaction));
        assertTrue(new ProviderB().process(transaction));
    }

    @Test
    void providersFailProcessingWhenUnavailable() {

        Transaction transaction = validTransaction();

        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();

        providerA.setAvailable(false);
        providerB.setAvailable(false);

        assertFalse(providerA.process(transaction));
        assertFalse(providerB.process(transaction));
    }

    @Test
    void providersRejectUnsupportedBanks() {

        Transaction transaction = new Transaction(
                new BigDecimal("500.00"),
                "UNKNOWN_BANK",
                TEST_TIMESTAMP
        );

        assertFalse(new ProviderA().process(transaction));
        assertFalse(new ProviderB().process(transaction));
    }

    @Test
    void providersFailForNullTransaction() {

        assertFalse(new ProviderA().process(null));
        assertFalse(new ProviderB().process(null));
    }

    @Test
    void bankSupportIgnoresCaseAndSurroundingWhitespace() {

        ProviderA provider = new ProviderA();

        assertTrue(provider.supportsBank(" fnb "));
        assertTrue(provider.supportsBank("FNB"));
        assertTrue(provider.supportsBank("Standard Bank"));
    }
}
