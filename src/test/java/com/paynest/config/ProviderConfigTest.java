package com.paynest.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

public class ProviderConfigTest {

    /**
     * Test that the supported banks set is immutable.
     */
    @Test
    void createsImmutableSupportedBankSet() {

        ProviderConfig config =
                new ProviderConfig(
                        "ProviderA",
                        Set.of("FNB")
                );

        assertEquals(
                "ProviderA",
                config.providerId());

        assertTrue(
                config.supportedBanks()
                        .contains("FNB"));

        assertThrows(
                UnsupportedOperationException.class,
                () -> config.supportedBanks()
                        .add("CAPITEC"));
    }

    /**
     * Test that a blank provider id is rejected.
     */
    @Test
    void rejectsBlankProviderId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ProviderConfig(
                        "",
                        Set.of("FNB")
                ));
    }

    /**
     * Test that a null provider id is rejected.
     */
    @Test
    void normalisesBankNamesToUpperCase() {

        ProviderConfig config =
                new ProviderConfig(
                        "ProviderA",
                        Set.of("fnb")
                );

        assertTrue(
                config.supportedBanks()
                        .contains("FNB"));
    }
}
