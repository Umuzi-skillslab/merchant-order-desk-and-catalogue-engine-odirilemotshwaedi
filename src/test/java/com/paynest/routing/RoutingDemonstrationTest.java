package com.paynest.routing;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;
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
 * Unit tests for the DefaultRoutingEngine class.
 * These tests cover various routing scenarios to ensure that the routing engine
 * behaves as expected based on transaction attributes and routing rules.
 */

class RoutingDemonstrationTest {

    //Supported low-value transactions use the primary provider.
    @Test
    void lowAmountTransactionRoutesSuccessfully() {

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
                List.of(
                        new ProviderA(true)
                )
        );

        RouteDecision decision = engine.route(
                new Transaction(
                        new BigDecimal("500"),
                        "FNB",
                        Instant.now()
                )
        );

        assertNotNull(
                decision.getSelectedProvider());

        assertEquals(
                ProviderA.class,
                decision.getSelectedProvider().getClass());

        assertFalse(
                decision.isFallbackUsed());

        assertEquals(
                List.of(
                        "BankSupportRule=true",
                        "AmountRoutingRule=true",
                        "FallbackRule=false"
                ),
                decision.getAppliedRules()
        );
    }
    
    //Unsupported banks must not route and must not use fallback.
    @Test
    void unsupportedBankReturnsNoProvider() {

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
                List.of(
                        new ProviderA(true)
                )
        );

        RouteDecision decision = engine.route(
                new Transaction(
                        new BigDecimal("500"),
                        "UNSUPPORTED_BANK",
                        Instant.now()
                )
        );

        assertNull(
                decision.getSelectedProvider());

        assertFalse(
                decision.isFallbackUsed());

        assertTrue(
                decision.getReason()
                        .contains("UNSUPPORTED_BANK"));

        assertEquals(
                List.of(
                        "BankSupportRule=false",
                        "AmountRoutingRule=true",
                        "FallbackRule=false"
                ),
                decision.getAppliedRules()
        );
    }
    
    /**
     * Supported transactions that do not match the primary amount
     * rule should use the configured fallback provider.
    */
    @Test
    void fallbackRuleIsAppliedWhenNoPrimaryRuleMatches() {

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
                List.of(
                        new ProviderA(true),
                        new ProviderB(true)
                )
        );

        RouteDecision decision = engine.route(
                new Transaction(
                        new BigDecimal("10000"),
                        "FNB",
                        Instant.now()
                )
        );

        assertEquals(
                ProviderB.class,
                decision.getSelectedProvider().getClass());

        assertTrue(
                decision.isFallbackUsed());

        assertEquals(
                "No primary amount rule matched and ProviderA is not selected. "
                        + "Fallback ProviderB engaged.",
                decision.getReason());

        assertEquals(
                List.of(
                        "BankSupportRule=true",
                        "AmountRoutingRule=false",
                        "FallbackRule=true"
                ),
                decision.getAppliedRules()
        );
    }
     
    /**
     * Routing decisions should record the rules evaluated and
     * whether each rule matched.
    */
    @Test
    void recordsAppliedRulesInAuditTrail() {

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
                List.of(
                        new ProviderA(true),
                        new ProviderB(true)
                )
        );

        RouteDecision decision = engine.route(
                new Transaction(
                        new BigDecimal("10000"),
                        "FNB",
                        Instant.now()
                )
        );

        assertEquals(
                List.of(
                        "BankSupportRule=true",
                        "AmountRoutingRule=false",
                        "FallbackRule=true"
                ),
                decision.getAppliedRules()
        );
    }

    //If ProviderA is unavailable, routing should fall back to ProviderB
    @Test
    void unavailableProviderAFallsBackToAvailableProviderB() {

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
                List.of(
                        new ProviderA(false),
                        new ProviderB(true)
                )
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

        assertTrue(
                decision.isFallbackUsed());

        assertTrue(
                decision.getReason()
                        .contains("ProviderA unavailable"));
    }

    /**
     * Provider selection should be based on policy rather than
     * the order providers appear in a list.
     */
    @Test
    void providerSelectionDoesNotDependOnListOrder() {

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(
                        supportedFnbRule(),
                        new AmountRoutingRule(1, routingConfig()),
                        new FallbackRule(2)
                ),
                List.of(
                        new ProviderB(true),
                        new ProviderA(true)
                )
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

        assertFalse(
                decision.isFallbackUsed());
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