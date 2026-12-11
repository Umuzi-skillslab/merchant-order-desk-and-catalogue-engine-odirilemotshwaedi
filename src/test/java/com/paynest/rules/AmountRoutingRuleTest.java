
package com.paynest.rules;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AmountRoutingRuleTest {

    private static final Instant TEST_TIMESTAMP =
            Instant.parse("2026-12-11T10:00:00Z");

    @Test
    void matchesAmountBelowThreshold() {

        AmountRoutingRule rule =
                new AmountRoutingRule(1, routingConfig());

        assertTrue(
                rule.matches(transaction("500")));
    }

    @Test
    void matchesAmountAtThreshold() {

        AmountRoutingRule rule =
                new AmountRoutingRule(1, routingConfig());

        assertTrue(
                rule.matches(transaction("1000")));
    }

    @Test
    void rejectsAmountAboveThreshold() {

        AmountRoutingRule rule =
                new AmountRoutingRule(1, routingConfig());

        assertFalse(
                rule.matches(transaction("5000")));
    }

    private static Transaction transaction(String amount) {

        return new Transaction(
                new BigDecimal(amount),
                "FNB",
                TEST_TIMESTAMP);
    }

    private static RoutingConfig routingConfig() {

        RoutingConfig config = new RoutingConfig();

        config.setThresholds(
                Map.of("smallPayment", 1_000.0));

        return config;
    }
}
