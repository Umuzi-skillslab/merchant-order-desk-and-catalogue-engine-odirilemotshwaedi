package com.paynest.routing;

import com.paynest.domain.Transaction;
import com.paynest.config.RoutingConfig;
import com.paynest.providers.PaymentProvider;
import com.paynest.providers.ProviderA;
import com.paynest.providers.ProviderB;
import com.paynest.providers.ProviderC;
import com.paynest.rules.AmountRoutingRule;
import com.paynest.rules.BankSupportRule;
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
        AmountRoutingRule matchingRule =
                new AmountRoutingRule(1, routingConfig());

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
        PaymentProvider providerA = new ProviderA(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(supportedFnbRule()),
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
        PaymentProvider providerA = new ProviderA(true);
        PaymentProvider providerB = new ProviderB(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig())
                ),
                List.of(providerA, providerB)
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
                routingConfig()
        );
    }

    private static RoutingConfig routingConfig() {
        return new RoutingConfig(
                new BigDecimal("1000"),
                Set.of("FNB"),
                Set.of("Capitec"),
                Set.of("Nedbank")
        );
    }

    @Test
    void usesProviderCWhenProviderAAndProviderBUnavailable() {

        PaymentProvider providerA = new ProviderA(false);

        PaymentProvider providerB = new ProviderB(false);

        PaymentProvider providerC = new ProviderC(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(
                                1,
                                routingConfig())
                ),
                List.of(
                        providerA,
                        providerB,
                        providerC)
        );

        Transaction transaction = new Transaction(
                new BigDecimal("500"),
                "FNB",
                Instant.now()
        );

        RouteDecision decision =
                engine.route(transaction);

        assertNotNull(
                decision.getSelectedProvider());

        assertEquals(
                ProviderC.class,
                decision.getSelectedProvider().getClass());

        assertTrue(
                decision.isFallbackUsed());

        assertEquals(
                List.of(
                        "BankSupportRule",
                        "AmountRoutingRule"),
                        decision.getAppliedRules());
    }
}

