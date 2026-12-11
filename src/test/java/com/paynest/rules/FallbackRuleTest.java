
package com.paynest.rules;

import com.paynest.domain.Transaction;
import com.paynest.providers.ProviderA;
import com.paynest.providers.ProviderB;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FallbackRuleTest {

    private static final Instant TEST_TIMESTAMP =
            Instant.parse("2026-12-11T10:00:00Z");

    @Test
    void fallbackRuleMatchesWhenAlternateProviderCanRoute() {

        ProviderA primary = new ProviderA();
        primary.setAvailable(false);

        FallbackRule rule =
                new FallbackRule(
                        100,
                        List.of(primary, new ProviderB()));

        assertTrue(rule.matches(transaction("FNB")));
    }

    @Test
    void fallbackRuleRejectsNullTransaction() {

        FallbackRule rule =
                new FallbackRule(
                        100,
                        List.of(new ProviderA(), new ProviderB()));

        assertFalse(rule.matches(null));
    }

    @Test
    void fallbackRuleRejectsWhenAllProvidersAreUnavailable() {

        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();

        providerA.setAvailable(false);
        providerB.setAvailable(false);

        FallbackRule rule =
                new FallbackRule(
                        100,
                        List.of(providerA, providerB));

        assertFalse(rule.matches(transaction("FNB")));
    }

    @Test
    void fallbackRuleRejectsUnsupportedBank() {

        ProviderA providerA = new ProviderA();
        providerA.setAvailable(false);

        FallbackRule rule =
                new FallbackRule(
                        100,
                        List.of(providerA, new ProviderB()));

        assertFalse(rule.matches(transaction("UNKNOWN_BANK")));
    }

    private static Transaction transaction(String bank) {

        return new Transaction(
                new BigDecimal("10000"),
                bank,
                TEST_TIMESTAMP);
    }
}
