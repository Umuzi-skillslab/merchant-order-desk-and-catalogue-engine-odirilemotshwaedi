package com.paynest.routing;

import com.paynest.config.ProviderConfig;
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
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RoutingDemonstrationTest {

        /**
         * Demonstrates the routing engine in action with a sample transaction.
         */
        @Test
        void lowAmountTransactionRoutesSuccessfully() {

                RoutingEngine engine = new DefaultRoutingEngine(
                        routingConfig(),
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

                assertNotNull(decision.getSelectedProvider());

                assertEquals(
                        ProviderA.class,
                        decision.getSelectedProvider().getClass());

                assertFalse(decision.isFallbackUsed());

                assertEquals(
                        List.of(
                                "BankSupportRule=true",
                                "AmountRoutingRule=true",
                                "FallbackRule=false"
                        ),
                        decision.getAppliedRules());
        }

        /**
         * Demonstrates the routing engine in action with a sample transaction that exceeds the amount threshold.
         */
        @Test
        void unsupportedBankReturnsNoProvider() {

                RoutingEngine engine = new DefaultRoutingEngine(
                        routingConfig(),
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

                assertEquals(
                        "Bank 'UNSUPPORTED_BANK' is not supported by any provider.",
                        decision.getReason());
        }

        /**
         * Demonstrates that routing rules are evaluated in order of priority.
         */
        @Test
        void fallbackRuleIsAppliedWhenNoPrimaryRuleMatches() {

                RoutingConfig config =
                        sharedFnbRoutingConfig();

                RoutingEngine engine = new DefaultRoutingEngine(
                        config,
                        List.of(
                                new BankSupportRule(0, config),
                                new AmountRoutingRule(1, config),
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
                        List.of(
                                "BankSupportRule=true",
                                "AmountRoutingRule=false",
                                "FallbackRule=true",
                                "ProviderFailover=true"
                        ),
                        decision.getAppliedRules());
        }

        /**
         * Demonstrates that routing rules are evaluated in order of priority.
         */
        @Test
        void recordsAppliedRulesInAuditTrail() {

                RoutingConfig config =
                        sharedFnbRoutingConfig();

                RoutingEngine engine = new DefaultRoutingEngine(
                        config,
                        List.of(
                                new BankSupportRule(0, config),
                                new AmountRoutingRule(1, config),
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
                                "FallbackRule=true",
                                "ProviderFailover=true"
                        ),
                        decision.getAppliedRules());
        }

        /**
         * Demonstrates that routing rules are evaluated in order of priority.
         */
        @Test
        void unavailableProviderAFallsBackToAvailableProviderB() {

                RoutingConfig config =
                        sharedFnbRoutingConfig();

                RoutingEngine engine = new DefaultRoutingEngine(
                        config,
                        List.of(
                                new BankSupportRule(0, config),
                                new AmountRoutingRule(1, config),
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

                assertTrue(
                        decision.isFallbackUsed());

                assertEquals(
                        List.of(
                                "BankSupportRule=true",
                                "AmountRoutingRule=true",
                                "FallbackRule=false",
                                "ProviderFailover=true"
                        ),
                        decision.getAppliedRules());
        }

        /**
         * Demonstrates that routing rules are evaluated in order of priority.
         */
        @Test
        void providerSelectionDoesNotDependOnListOrder() {

                RoutingEngine engine = new DefaultRoutingEngine(
                        routingConfig(),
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

        /**
         * Demonstrates that routing rules are evaluated in order of priority.
         */
        @Test
        void bankSupportedOnlyByFallbackProviderDoesNotUseUnsupportedPrimaryRail() {

                RoutingEngine engine = new DefaultRoutingEngine(
                        routingConfig(),
                        List.of(
                                new BankSupportRule(0, routingConfig()),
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
                                new BigDecimal("500"),
                                "CAPITEC",
                                Instant.now()
                        )
                );

                assertEquals(
                        ProviderB.class,
                        decision.getSelectedProvider().getClass());

                assertEquals(
                        List.of(
                                "BankSupportRule=true",
                                "AmountRoutingRule=true",
                                "FallbackRule=false",
                                "ProviderFailover=true"
                        ),
                        decision.getAppliedRules());
        }

        /**
         * Demonstrates that routing rules are evaluated in order of priority.
         */
        @Test
        void noEligibleFallbackProviderIsAvailableForBank() {

                RoutingEngine engine = new DefaultRoutingEngine(
                        routingConfig(),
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

                assertNull(
                        decision.getSelectedProvider());

                assertTrue(
                        decision.isFallbackUsed());

                assertEquals(
                        "No primary provider qualified and no eligible fallback provider was available.",
                        decision.getReason());
        }

        /**
         * Demonstrates that routing rules are evaluated in order of priority.
         */
        private static BankSupportRule supportedFnbRule() {
                return new BankSupportRule(
                        0,
                        routingConfig());
        }

        /**
         * Demonstrates that routing rules are evaluated in order of priority.
         */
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

        /**
         * Demonstrates that routing rules are evaluated in order of priority.
         */
        private static RoutingConfig sharedFnbRoutingConfig() {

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
                                        Set.of("FNB")
                                )
                        )
                );
        }
}