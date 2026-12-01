package com.paynest.providers;

import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ProviderATest {

    @Test
    void providerIsAvailableWhenConstructedAsAvailable() {
        ProviderA provider = new ProviderA(true);

        assertTrue(provider.isAvailable());
    }

    @Test
    void providerIsUnavailableWhenConstructedAsUnavailable() {
        ProviderA provider = new ProviderA(false);

        assertFalse(provider.isAvailable());
    }

    @Test
    void availabilityCanBeChanged() {
        ProviderA provider = new ProviderA(true);

        provider.setAvailable(false);

        assertFalse(provider.isAvailable());
    }

    @Test
    void processSucceedsWhenProviderIsAvailable() {
        ProviderA provider = new ProviderA(true);

        Transaction transaction = new Transaction(
                new BigDecimal("500.00"),
                "FNB",
                Instant.now()
        );

        assertTrue(provider.process(transaction));
    }

    @Test
    void processFailsWhenProviderIsUnavailable() {
        ProviderA provider = new ProviderA(false);

        Transaction transaction = new Transaction(
                new BigDecimal("500.00"),
                "FNB",
                Instant.now()
        );

        assertFalse(provider.process(transaction));
    }

    @Test
    void processFailsForNullTransaction() {
        ProviderA provider = new ProviderA(true);

        assertFalse(provider.process(null));
    }
}
