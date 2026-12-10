package com.paynest.providers;

import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class PaymentProviderContractTest {

    /**
     * Test that all providers are available when constructed as available.
     */
    @Test
    void allProvidersAreAvailableWhenConstructedAsAvailable() {

        assertTrue(
                new ProviderA(true)
                        .isAvailable());

        assertTrue(
                new ProviderB(true)
                        .isAvailable());
    }

    /**
     * Test that all providers are unavailable when constructed as unavailable.
     */
    @Test
    void allProvidersAreUnavailableWhenConstructedAsUnavailable() {

        assertFalse(
                new ProviderA(false)
                        .isAvailable());

        assertFalse(
                new ProviderB(false)
                        .isAvailable());
    }

    /**
     * Test that the availability of all providers can be changed after construction.
     */
    @Test
    void availabilityCanBeChanged() {

        ProviderA providerA =
                new ProviderA(true);

        ProviderB providerB =
                new ProviderB(true);

        providerA.setAvailable(false);
        providerB.setAvailable(false);

        assertFalse(
                providerA.isAvailable());

        assertFalse(
                providerB.isAvailable());
    }

    /**
     * Test that all providers process valid transactions when available.
     */
    @Test
    void allProvidersProcessValidTransactionsWhenAvailable() {

        Transaction transaction =
                new Transaction(
                        new BigDecimal("500.00"),
                        "FNB",
                        Instant.now()
                );

        assertTrue(
                new ProviderA(true)
                        .process(transaction));

        assertTrue(
                new ProviderB(true)
                        .process(transaction));
    }

    /**
     * Test that all providers fail to process transactions when unavailable.
     */
    @Test
    void allProvidersFailProcessingWhenUnavailable() {

        Transaction transaction =
                new Transaction(
                        new BigDecimal("500.00"),
                        "FNB",
                        Instant.now()
                );

        assertFalse(
                new ProviderA(false)
                        .process(transaction));

        assertFalse(
                new ProviderB(false)
                        .process(transaction));
    }

    /**
     * Test that all providers fail to process transactions with null amounts.
     */
    @Test
    void allProvidersFailForNullTransaction() {

        assertFalse(
                new ProviderA(true)
                        .process(null));

        assertFalse(
                new ProviderB(true)
                        .process(null));
    }
}
