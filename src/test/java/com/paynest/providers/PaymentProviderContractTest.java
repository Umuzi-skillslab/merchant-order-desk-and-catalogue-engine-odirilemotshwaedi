package com.paynest.providers;

import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class PaymentProviderContractTest {

    @Test
    void allProvidersAreAvailableWhenConstructedAsAvailable() {

        assertTrue(new ProviderA(true).isAvailable());
        assertTrue(new ProviderB(true).isAvailable());
        assertTrue(new ProviderC(true).isAvailable());
    }

    @Test
    void allProvidersAreUnavailableWhenConstructedAsUnavailable() {

        assertFalse(new ProviderA(false).isAvailable());
        assertFalse(new ProviderB(false).isAvailable());
        assertFalse(new ProviderC(false).isAvailable());
    }

    @Test
    void availabilityCanBeChanged() {

        ProviderA providerA = new ProviderA(true);
        ProviderB providerB = new ProviderB(true);
        ProviderC providerC = new ProviderC(true);

        providerA.setAvailable(false);
        providerB.setAvailable(false);
        providerC.setAvailable(false);

        assertFalse(providerA.isAvailable());
        assertFalse(providerB.isAvailable());
        assertFalse(providerC.isAvailable());
    }

    @Test
    void allProvidersProcessValidTransactionsWhenAvailable() {

        Transaction transaction = new Transaction(
                new BigDecimal("500.00"),
                "FNB",
                Instant.now()
        );

        assertTrue(new ProviderA(true).process(transaction));
        assertTrue(new ProviderB(true).process(transaction));
        assertTrue(new ProviderC(true).process(transaction));
    }

    @Test
    void allProvidersFailProcessingWhenUnavailable() {

        Transaction transaction = new Transaction(
                new BigDecimal("500.00"),
                "FNB",
                Instant.now()
        );

        assertFalse(new ProviderA(false).process(transaction));
        assertFalse(new ProviderB(false).process(transaction));
        assertFalse(new ProviderC(false).process(transaction));
    }

    @Test
    void allProvidersFailForNullTransaction() {

        assertFalse(new ProviderA(true).process(null));
        assertFalse(new ProviderB(true).process(null));
        assertFalse(new ProviderC(true).process(null));
    }
}