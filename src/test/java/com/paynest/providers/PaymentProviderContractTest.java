package com.paynest.providers;

import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for PaymentProvider implementations.
 * These tests ensure that all PaymentProvider implementations
 * adhere to the expected behavior defined by the PaymentProvider interface.
 */
class PaymentProviderContractTest {

    /**
     * Test that all providers are available when constructed as available.
     */
    @Test
    void allProvidersAreAvailableWhenConstructedAsAvailable() {

        assertTrue(
                new ProviderA(
                        true,
                        Set.of("FNB")
                ).isAvailable());

        assertTrue(
                new ProviderB(
                        true,
                        Set.of("CAPITEC")
                ).isAvailable());
    }

    /**
     * Test that all providers are unavailable when constructed as unavailable.
     */
    @Test
    void allProvidersAreUnavailableWhenConstructedAsUnavailable() {

        assertFalse(
                new ProviderA(
                        false,
                        Set.of("FNB")
                ).isAvailable());

        assertFalse(
                new ProviderB(
                        false,
                        Set.of("CAPITEC")
                ).isAvailable());
    }

    /**
     * Test that the availability of providers can be changed after construction.
     */
    @Test
    void availabilityCanBeChanged() {

        ProviderA providerA =
                new ProviderA(
                        true,
                        Set.of("FNB")
                );

        ProviderB providerB =
                new ProviderB(
                        true,
                        Set.of("CAPITEC")
                );

        providerA.setAvailable(false);
        providerB.setAvailable(false);

        assertFalse(providerA.isAvailable());
        assertFalse(providerB.isAvailable());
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
                new ProviderA(
                        true,
                        Set.of("FNB")
                ).process(transaction));

        assertTrue(
                new ProviderB(
                        true,
                        Set.of("FNB")
                ).process(transaction));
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
                new ProviderA(
                        false,
                        Set.of("FNB")
                ).process(transaction));

        assertFalse(
                new ProviderB(
                        false,
                        Set.of("FNB")
                ).process(transaction));
    }

    /**
     * Test that all providers fail to process null transactions.
     */
    @Test
    void allProvidersFailForNullTransaction() {

        assertFalse(
                new ProviderA(
                        true,
                        Set.of("FNB")
                ).process(null));

        assertFalse(
                new ProviderB(
                        true,
                        Set.of("CAPITEC")
                ).process(null));
    }

    /**
     * Test that all providers fail to process transactions from unsupported banks.
     */
    @Test
    void providersSupportConfiguredBanks() {

        ProviderA providerA =
                new ProviderA(
                        true,
                        Set.of("FNB")
                );

        ProviderB providerB =
                new ProviderB(
                        true,
                        Set.of("CAPITEC")
                );

        assertTrue(
                providerA.supportsBank("FNB"));

        assertTrue(
                providerB.supportsBank("CAPITEC"));
    }

    /**
     * Test that all providers reject transactions from unsupported banks.
     */
    @Test
    void providersRejectUnsupportedBanks() {

        ProviderA providerA =
                new ProviderA(
                        true,
                        Set.of("FNB")
                );

        ProviderB providerB =
                new ProviderB(
                        true,
                        Set.of("CAPITEC")
                );

        assertFalse(
                providerA.supportsBank("CAPITEC"));

        assertFalse(
                providerB.supportsBank("FNB"));
    }
}