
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
                        "fallback.attempted = false"));

                assertTrue(decision.getAppliedRules().contains(
                        "fallback.succeeded = false"));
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
                        "Fallback attempted = true"));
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
                        "fallback.attempted = true"));

                assertTrue(decision.getAppliedRules().contains(
                        "fallback.succeeded = true"));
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
                        "fallback.attempted = true"));

                assertTrue(decision.getAppliedRules().contains(
                        "fallback.succeeded = false"));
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

                assertTrue(decision.getReason().contains("Fallback"));
        }

        @Test
        void everyConfiguredRuleIsEvaluatedOnceAndItsExactResultIsAudited() {
                java.util.concurrent.atomic.AtomicInteger bankCalls =
                        new java.util.concurrent.atomic.AtomicInteger();
                java.util.concurrent.atomic.AtomicInteger amountCalls =
                        new java.util.concurrent.atomic.AtomicInteger();
                java.util.concurrent.atomic.AtomicInteger fallbackCalls =
                        new java.util.concurrent.atomic.AtomicInteger();

                BankSupportRule bankRule = new BankSupportRule(0) {
                @Override
                public boolean matches(RoutingContext context) {
                        bankCalls.incrementAndGet();
                        return true;
                }
                };
                AmountRoutingRule amountRule = new AmountRoutingRule(1) {
                @Override
                public boolean matches(RoutingContext context) {
                        amountCalls.incrementAndGet();
                        return false;
                }
                };
                FallbackRule fallbackRule = new FallbackRule(2) {
                @Override
                public boolean matches(RoutingContext context) {
                        fallbackCalls.incrementAndGet();
                        return false;
                }
                };

                RoutingEngine engine = new DefaultRoutingEngine(
                        List.of(bankRule, amountRule, fallbackRule),
                        List.of(new ProviderA(), new ProviderB()),
                        new RoutingConfig());

                RouteDecision decision = engine.route(transaction("2500", "FNB"));

                assertEquals(1, bankCalls.get());
                assertEquals(1, amountCalls.get());
                assertEquals(1, fallbackCalls.get());
                assertEquals("ProviderA", decision.getSelectedProvider().getProviderId());
                assertTrue(decision.getAppliedRules().contains("BankSupportRule = true (priority = 0)"));
                assertTrue(decision.getAppliedRules().contains("AmountRoutingRule = false (priority = 1)"));
                assertTrue(decision.getAppliedRules().contains("FallbackRule = false (priority = 2)"));
        }

        @Test
        void fallbackConfigurationWithoutBankSupportRuleIsRejectedAtConstruction() {
                assertThrows(IllegalArgumentException.class, () ->
                        new DefaultRoutingEngine(
                                List.of(new AmountRoutingRule(1), new FallbackRule(2)),
                                List.of(new ProviderA(), new ProviderB()),
                                new RoutingConfig()));
        }

        @Test
        void fallbackMustRunAfterAmountAndBankSupportRules() {
                assertThrows(IllegalArgumentException.class, () ->
                        new DefaultRoutingEngine(
                                List.of(new AmountRoutingRule(1),
                                        new FallbackRule(2),
                                        new BankSupportRule(3)),
                                List.of(new ProviderA(), new ProviderB()),
                                new RoutingConfig()));

                assertThrows(IllegalArgumentException.class, () ->
                        new DefaultRoutingEngine(
                                List.of(new BankSupportRule(1),
                                        new AmountRoutingRule(2),
                                        new FallbackRule(2)),
                                List.of(new ProviderA(), new ProviderB()),
                                new RoutingConfig()));
        }

        @Test
        void engineUsesBankSupportRulePredicateResult() {

                BankSupportRule rejectingRule = new BankSupportRule(0) {

                        @Override
                        public boolean matches(RoutingContext context) {

                                return false;
                        }

                        @Override
                        public String ruleName() { 
                                
                                return "BankSupportRule";
                        }
                };
                
                RoutingEngine engine = new DefaultRoutingEngine(
                        List.of(rejectingRule, new AmountRoutingRule(1), new FallbackRule(2)),
                        List.of(new ProviderA(), new ProviderB()), new RoutingConfig());

                RouteDecision decision = engine.route(transaction("500", "FNB"));

                assertNull(decision.getSelectedProvider());
                assertFalse(decision.isFallbackUsed());
                assertTrue(decision.getAppliedRules().contains("BankSupportRule = false (priority = 0)"));
        }

        @Test
        void engineUsesFallbackRulePredicateResult() {

                ProviderA providerA = new ProviderA();
                providerA.setAvailable(false);
                FallbackRule rejectingRule = new FallbackRule(2) {
                @Override
                public boolean matches(RoutingContext context) {
                        return false;
                }
                @Override
                public String ruleName() { return "FallbackRule"; }
                };
                RoutingEngine engine = new DefaultRoutingEngine(
                        List.of(new BankSupportRule(0), new AmountRoutingRule(1), rejectingRule),
                        List.of(providerA, new ProviderB()), new RoutingConfig());

                RouteDecision decision = engine.route(transaction("2500", "FNB"));

                assertNull(decision.getSelectedProvider());
                assertFalse(decision.isFallbackUsed());
                assertTrue(decision.getAppliedRules().contains("FallbackRule = false (priority = 2)"));
                assertTrue(decision.getReason().contains("Fallback could not select"));
        }

        @Test
        void missingPreferredProviderUsesEligibleFallback() {

                RoutingConfig config = new RoutingConfig();
                config.setProviderPriority(List.of("ProviderMissing", "ProviderB"));

                RoutingEngine engine = engine(List.of(new ProviderB()), config);
                RouteDecision decision = engine.route(transaction("2500", "FNB"));

                assertEquals("ProviderB", decision.getSelectedProvider().getProviderId());
                assertTrue(decision.isFallbackUsed());
                assertTrue(decision.getReason().contains("not registered"));
                assertTrue(decision.getReason().contains("ProviderB"));
                assertTrue(decision.getAppliedRules().contains("FallbackRule = true (priority = 2)"));
        }

        @Test
        void changingSmallPaymentThresholdChangesSelectedProvider() {

                RoutingConfig config = new RoutingConfig();
                config.setThresholds(java.util.Map.of(
                        "smallPayment", new BigDecimal("1000.00")));
                RoutingEngine defaultPolicy = engine(
                        List.of(new ProviderA(), new ProviderB()), config);
                RouteDecision standardDecision = defaultPolicy.route(transaction("1500", "FNB"));
                assertEquals("ProviderA", standardDecision.getSelectedProvider().getProviderId());

                config.setThresholds(java.util.Map.of(
                        "smallPayment", new BigDecimal("2000.00")));
                RoutingEngine changedPolicy = engine(
                        List.of(new ProviderA(), new ProviderB()), config);
                RouteDecision smallDecision = changedPolicy.route(transaction("1500", "FNB"));
                assertEquals("ProviderB", smallDecision.getSelectedProvider().getProviderId());
                assertFalse(smallDecision.isFallbackUsed());
                assertTrue(smallDecision.getAppliedRules().contains("AmountRoutingRule = true (priority = 1)"));
                assertTrue(smallDecision.getReason().contains("small-payment"));
        }

        @Test
        void fallbackUsesFirstEligibleProviderInConfiguredPriorityOrder() {
                ProviderA preferred = new ProviderA();
                preferred.setAvailable(false);
                PaymentProvider providerB = new TestProvider("ProviderB", true);
                PaymentProvider providerC = new TestProvider("ProviderC", true);

                RoutingConfig config = new RoutingConfig();
                config.setProviderPriority(List.of("ProviderA", "ProviderC", "ProviderB"));
                config.setSmallPaymentProviderId("ProviderB");

                RoutingEngine engine = new DefaultRoutingEngine(
                        List.of(new BankSupportRule(0), new AmountRoutingRule(1),
                                new FallbackRule(2)),
                        List.of(preferred, providerB, providerC), config);

                RouteDecision decision = engine.route(transaction("2500", "FNB"));

                assertEquals("ProviderC", decision.getSelectedProvider().getProviderId());
                assertTrue(decision.isFallbackUsed());
        }

        @Test
        void unlistedFallbackProvidersUseCaseInsensitiveAlphabeticalTieBreak() {
                RoutingConfig config = new RoutingConfig();
                config.setProviderPriority(List.of("ProviderMissing"));
                config.setSmallPaymentProviderId("ProviderMissing");

                PaymentProvider zebra = new TestProvider("zebraRail", true);
                PaymentProvider alpha = new TestProvider("AlphaRail", true);
                PaymentProvider beta = new TestProvider("BetaRail", true);

                RoutingEngine engine = new DefaultRoutingEngine(
                        List.of(new BankSupportRule(0), new AmountRoutingRule(1),
                                new FallbackRule(2)),
                        List.of(zebra, beta, alpha), config);

                RouteDecision decision = engine.route(transaction("2500", "FNB"));

                assertEquals("AlphaRail", decision.getSelectedProvider().getProviderId());
                assertTrue(decision.isFallbackUsed());
                assertTrue(decision.getAppliedRules().contains("fallback.provider = AlphaRail"));
        }

        @Test
        void twoOtherwiseEquivalentDecisionsReceiveDifferentIdentifiers() {
                RoutingEngine engine = engine(
                        List.of(new ProviderA(), new ProviderB()), new RoutingConfig());

                RouteDecision first = engine.route(transaction("500", "FNB"));
                RouteDecision second = engine.route(transaction("500", "FNB"));

                assertNotEquals(first.getDecisionId(), second.getDecisionId());
                assertEquals(first.getTransactionTimestamp(), second.getTransactionTimestamp());
        }

        @Test
        void decisionAuditIncludesUniqueIdentifierAndTransactionTimestamp() {
                RouteDecision decision = engine(
                        List.of(new ProviderA(), new ProviderB()),
                        new RoutingConfig()).route(transaction("500", "FNB"));

                assertNotNull(decision.getDecisionId());
                assertEquals(TIME, decision.getTransactionTimestamp());
                assertTrue(decision.getAppliedRules().contains("decision.id = " + decision.getDecisionId()));
                assertTrue(decision.getAppliedRules().contains("transaction.timestamp = " + TIME));
        }

        private static final class TestProvider implements PaymentProvider {
                private final String id;
                private final boolean available;

                private TestProvider(String id, boolean available) {
                        this.id = id;
                        this.available = available;
                }

                @Override public boolean process(Transaction transaction) { return true; }
                @Override public boolean isAvailable() { return available; }
                @Override public String getProviderId() { return id; }
                @Override public boolean supportsBank(String bank) { return "FNB".equalsIgnoreCase(bank); }
        }

        private static RoutingEngine engine(
                List<PaymentProvider> providers,
                RoutingConfig config) {

                return new DefaultRoutingEngine(
                        List.of(
                                new BankSupportRule(0),
                                new AmountRoutingRule(1),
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
