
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

import static org.junit.jupiter.api.Assertions.*;

class RoutingDemonstrationTest {

    private static final Instant TIME =
            Instant.parse("2026-12-11T10:00:00Z");

    @Test
    void lowAmountPrefersConfiguredSmallPaymentProvider() {

        RoutingConfig config = new RoutingConfig();

        RoutingEngine engine = engine(
                List.of(new ProviderA(), new ProviderB()),
                config);

        RouteDecision decision =
                engine.route(transaction("500", "FNB"));

        assertEquals(
                "ProviderB",
                decision.getSelectedProvider().getProviderId());

        assertFalse(decision.isFallbackUsed());

        assertTrue(decision.getAppliedRules().contains(
                "AmountRoutingRule = true (priority = 1)"));

        assertTrue(decision.getAppliedRules().contains(
                "Fallback attempted = false"));

        assertTrue(decision.getAppliedRules().contains(
                "Fallback succeeded = false"));
    }

    @Test
    void standardAmountUsesConfiguredProviderPriority() {

        RoutingEngine engine = engine(
                List.of(new ProviderB(), new ProviderA()),
                new RoutingConfig());

        RouteDecision decision =
                engine.route(transaction("2500", "FNB"));

        assertEquals(
                "ProviderA",
                decision.getSelectedProvider().getProviderId());

        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void unsupportedBankReturnsNoProviderAndDoesNotAttemptFallback() {

        RoutingEngine engine = engine(
                List.of(new ProviderA(), new ProviderB()),
                new RoutingConfig());

        RouteDecision decision =
                engine.route(transaction("500", "UNKNOWN BANK"));

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());

        assertTrue(decision.getReason().contains("UNKNOWN BANK"));

        assertFalse(decision.getAppliedRules().contains(
                "Fallback attempted=true"));
    }

    @Test
    void unavailablePrimaryUsesAvailableFallbackProvider() {

        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();

        providerA.setAvailable(false);

        RoutingEngine engine = engine(
                List.of(providerA, providerB),
                new RoutingConfig());

        // Standard payment: ProviderA is the preferred rail.
        RouteDecision decision =
                engine.route(transaction("2500", "FNB"));

        assertEquals(
                "ProviderB",
                decision.getSelectedProvider().getProviderId());

        assertTrue(decision.isFallbackUsed());

        assertTrue(decision.getAppliedRules().contains(
                "Fallback attempted = true"));

        assertTrue(decision.getAppliedRules().contains(
                "Fallback succeeded = true"));
    }

    @Test
    void fallbackAttemptIsRecordedWhenAllProvidersAreUnavailable() {

        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();

        providerA.setAvailable(false);
        providerB.setAvailable(false);

        RoutingEngine engine = engine(
                List.of(providerA, providerB),
                new RoutingConfig());

        RouteDecision decision =
                engine.route(transaction("2500", "FNB"));

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());

        assertTrue(decision.getAppliedRules().contains(
                "Fallback attempted = true"));

        assertTrue(decision.getAppliedRules().contains(
                "Fallback succeeded = false"));
    }

    @Test
    void unsupportedPreferredProviderTriggersFallback() {

        RoutingEngine engine = engine(
                List.of(new ProviderA(), new ProviderB()),
                new RoutingConfig());

        // ProviderB is preferred for small payments but does not
        // support Standard Bank. ProviderA does.
        RouteDecision decision =
                engine.route(transaction("500", "STANDARD BANK"));

        assertEquals(
                "ProviderA",
                decision.getSelectedProvider().getProviderId());

        assertTrue(decision.isFallbackUsed());

        assertTrue(decision.getReason().contains("fallback"));
    }

    private static RoutingEngine engine(
            List<PaymentProvider> providers,
            RoutingConfig config) {

        return new DefaultRoutingEngine(
                List.of(
                        new BankSupportRule(0),
                        new AmountRoutingRule(1, config),
                        new FallbackRule(2)),
                providers,
                config);
    }

    private static Transaction transaction(
            String amount,
            String bank) {

        return new Transaction(
                new BigDecimal(amount),
                bank,
                TIME);
    }
}
