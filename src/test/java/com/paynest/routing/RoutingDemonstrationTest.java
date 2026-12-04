package com.paynest.routing;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;
import com.paynest.providers.ProviderA;
import com.paynest.providers.ProviderB;
import com.paynest.rules.AmountRoutingRule;
import com.paynest.rules.BankSupportRule;
import com.paynest.rules.FallbackRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Demonstrates the required routing scenarios:
 * 1. Low-value routing
 * 2. Unsupported bank handling
 * 3. Fallback routing
 * 4. Provider unavailability
 */
class RoutingDemonstrationTest {

    @Test
    void lowAmountTransactionRoutesSuccessfully() {

        PaymentProvider providerA = new ProviderA(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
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

        assertEquals(
                List.of(
                        "BankSupportRule=true",
                        "AmountRoutingRule=true",
                        "FallbackRule=false"
                ),
                decision.getAppliedRules());
    }

    @Test
    void unsupportedBankReturnsNoProvider() {

        PaymentProvider providerA = new ProviderA(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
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

        assertEquals(
                List.of(
                        "BankSupportRule=false",
                        "AmountRoutingRule=true",
                        "FallbackRule=false"
                ),
                decision.getAppliedRules());
    }

    @Test
    void fallbackRuleIsAppliedWhenNoPrimaryRuleMatches() {

        PaymentProvider providerA = new ProviderA(true);
        PaymentProvider providerB = new ProviderB(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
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

        assertEquals(
                List.of(
                        "BankSupportRule=true",
                        "AmountRoutingRule=false",
                        "FallbackRule=true"
                ),
                decision.getAppliedRules());

        assertEquals(
                ProviderB.class,
                decision.getSelectedProvider().getClass());
    }

    @Test
    void returnsNoProviderWhenProviderAAndProviderBUnavailable() {

        PaymentProvider providerA = new ProviderA(false);
        PaymentProvider providerB = new ProviderB(false);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
                List.of(providerA, providerB)
        );

        Transaction transaction = new Transaction(
                new BigDecimal("500"),
                "FNB",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertNull(decision.getSelectedProvider());

        assertFalse(decision.isFallbackUsed());

        assertEquals(
                "No payment provider is currently available.",
                decision.getReason());

        assertEquals(
                List.of(
                        "BankSupportRule=true",
                        "AmountRoutingRule=true",
                        "FallbackRule=false"
                ),
                decision.getAppliedRules());
    }

    @Test
    void providerSelectionDoesNotDependOnListOrder() {

        PaymentProvider providerB = new ProviderB(true);
        PaymentProvider providerA = new ProviderA(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
                List.of(providerB, providerA)
        );

        RouteDecision decision = engine.route(
                new Transaction(
                        new BigDecimal("500"),
                        "FNB",
                        Instant.now()
                )
        );

        assertEquals(
                ProviderA.class,
                decision.getSelectedProvider().getClass());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void unavailableProviderAFallsBackToAvailableProviderB() {

        PaymentProvider providerA = new ProviderA(false);
        PaymentProvider providerB = new ProviderB(true);

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
                List.of(providerA, providerB)
        );

        RouteDecision decision = engine.route(
                new Transaction(
                        new BigDecimal("500"),
                        "FNB",
                        Instant.now()
                )
        );

        assertEquals(
                ProviderB.class,
                decision.getSelectedProvider().getClass());
        assertTrue(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("ProviderA unavailable"));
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
                Set.of("Capitec")
        );
    }
}