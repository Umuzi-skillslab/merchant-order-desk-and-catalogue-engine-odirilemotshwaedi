package com.paynest.rules;

import com.paynest.config.RoutingConfig;
import com.paynest.config.ProviderConfig;
import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AmountRoutingRuleTest {

    /**
     * Transactions below the configured threshold should match.
     */
    @Test
    void matchesAmountBelowThreshold() {

        AmountRoutingRule rule =
                new AmountRoutingRule(
                        1,
                        routingConfig());

        Transaction transaction =
                new Transaction(
                        new BigDecimal("500"),
                        "FNB",
                        Instant.now());

        assertTrue(
                rule.matches(transaction));
    }

    /**
     * The threshold value itself should still match.
     */
    @Test
    void matchesAmountAtThreshold() {

        AmountRoutingRule rule =
                new AmountRoutingRule(
                        1,
                        routingConfig());

        Transaction transaction =
                new Transaction(
                        new BigDecimal("1000"),
                        "FNB",
                        Instant.now());

        assertTrue(
                rule.matches(transaction));
    }

    /**
     * Amounts above the configured threshold should not match.
     */
    @Test
    void rejectsAmountAboveThreshold() {

        AmountRoutingRule rule =
                new AmountRoutingRule(
                        1,
                        routingConfig());

        Transaction transaction =
                new Transaction(
                        new BigDecimal("5000"),
                        "FNB",
                        Instant.now());

        assertFalse(
                rule.matches(transaction));
    }

    private static RoutingConfig routingConfig() {

        return new RoutingConfig(
                new BigDecimal("1000"),
                "ProviderA",
                    "ProviderB",
                    Map.of(
                            "ProviderA",
                            new ProviderConfig(
                                    "ProviderA",
                                    Set.of("FNB")
                            ),
                            "ProviderB",
                            new ProviderConfig(
                                    "ProviderB",
                                    Set.of("CAPITEC")
                            )
                    )
            );
        }
}