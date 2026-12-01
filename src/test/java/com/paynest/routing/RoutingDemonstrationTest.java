package com.paynest.routing;

import com.paynest.domain.Transaction;
import com.paynest.config.RoutingConfig;
import com.paynest.providers.PaymentProvider;
import com.paynest.providers.ProviderA;
import com.paynest.providers.ProviderB;
import com.paynest.rules.BankSupportRule;
import com.paynest.rules.RoutingRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Demonstrates the three required routing scenarios:
 * 1. Low amount transaction
 * 2. Unsupported bank
 * 3. Fallback routing
 */
class RoutingDemonstrationTest {

    /**
     * Business rule:
     * Supported low-value transactions should route normally.
     */
    @Test
    void lowAmountTransactionRoutesSuccessfully() {

        RoutingRule matchingRule = new RoutingRule() {

            @Override
            public boolean matches(Transaction transaction) {
                return true;
            }

            @Override
            public int priority() {
                return 1;
            }
        };

        PaymentProvider providerA = new ProviderA(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(supportedFnbRule(), matchingRule),
                List.of(providerA)
        );

        Transaction transaction = new Transaction(
                new BigDecimal("500"),
                "FNB",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertNotNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    /**
     * Business rule:
     * Unsupported banks must not be routed and must not use fallback.
     */
    @Test
    void unsupportedBankReturnsNoProvider() {

        RoutingRule bankSupportRule = new RoutingRule() {

            @Override
            public boolean matches(Transaction transaction) {
                return false;
            }

            @Override
            public int priority() {
                return 1;
            }
        };

        PaymentProvider providerA = new ProviderA(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(supportedFnbRule(), bankSupportRule),
                List.of(providerA)
        );

        Transaction transaction = new Transaction(
                new BigDecimal("500"),
                "UNSUPPORTED_BANK",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    /**
     * Business rule:
     * When the bank is supported but no primary routing rule matches,
     * fallback routing should be used.
     */
    @Test
    void fallbackIsUsedWhenNoPrimaryRuleMatches() {

        RoutingRule nonMatchingRule = new RoutingRule() {

            @Override
            public boolean matches(Transaction transaction) {
                return false;
            }

            @Override
            public int priority() {
                return 1;
            }
        };

        PaymentProvider providerB = new ProviderB(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(supportedFnbRule(), nonMatchingRule),
                List.of(providerB)
        );

        Transaction transaction = new Transaction(
                new BigDecimal("10000"),
                "FNB",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertTrue(decision.isFallbackUsed());
        assertNotNull(decision.getSelectedProvider());
    }

    private static BankSupportRule supportedFnbRule() {
        return new BankSupportRule(
                0,
                new RoutingConfig(
                        BigDecimal.ZERO,
                        Set.of("FNB"),
                        Set.of("FNB")
                )
        );
    }
}

