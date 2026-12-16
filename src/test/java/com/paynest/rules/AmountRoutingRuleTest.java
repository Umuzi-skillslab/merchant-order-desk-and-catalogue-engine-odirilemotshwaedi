
package com.paynest.rules;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;
import com.paynest.routing.RoutingContext;
import com.paynest.providers.ProviderA;
import com.paynest.providers.ProviderB;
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
                        new AmountRoutingRule(1);

                assertTrue(
                        rule.matches(context(transaction("500"))));
        }

        @Test
        void matchesAmountAtThreshold() {

                AmountRoutingRule rule =
                        new AmountRoutingRule(1);

                assertTrue(
                        rule.matches(context(transaction("1000"))));
        }

        @Test
        void rejectsAmountAboveThreshold() {

                AmountRoutingRule rule =
                        new AmountRoutingRule(1);

                assertFalse(
                        rule.matches(context(transaction("5000"))));
        }

        private static Transaction transaction(String amount) {

                return new Transaction(
                        new BigDecimal(amount),
                        "FNB",
                        TEST_TIMESTAMP);
        }

        private static RoutingContext context(Transaction transaction) {
                RoutingConfig config = routingConfig();
                return new RoutingContext(transaction, java.util.List.of(new ProviderA(), new ProviderB()), config);
        }

        private static RoutingConfig routingConfig() {

                RoutingConfig config = new RoutingConfig();

                config.setThresholds(
                        Map.of("smallPayment", new BigDecimal("1000.00")));

                return config;
        }
}
