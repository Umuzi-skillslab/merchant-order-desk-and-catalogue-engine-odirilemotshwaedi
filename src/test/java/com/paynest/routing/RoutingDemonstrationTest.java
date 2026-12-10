package com.paynest.routing;

import com.paynest.config.RoutingConfig;
import com.paynest.config.ProviderConfig;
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
         * Supported low-value transactions use the primary provider.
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
                                new ProviderA(
                                        true,
                                        Set.of("FNB")
                                )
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
                        "Primary policy matched: amount 500 is at or below the configured threshold; ProviderA selected.",
                        decision.getReason());

                assertEquals(
                        List.of(
                                "BankSupportRule=true",
                                "AmountRoutingRule=true",
                                "FallbackRule=false"
                        ),
                        decision.getAppliedRules());
        }

        /**
         * Unsupported banks must not route and must not use fallback.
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
                                new ProviderA(
                                        true,
                                        Set.of("FNB")
                                )
                        )
                );

                RouteDecision decision = engine.route(
                        new Transaction(
                                new BigDecimal("500"),
                                "UNSUPPORTED_BANK",
                                Instant.now()
                        )
                );

                assertNull(decision.getSelectedProvider());

                assertFalse(decision.isFallbackUsed());

                assertEquals(
                        "Bank 'UNSUPPORTED_BANK' is not supported by any provider.",
                        decision.getReason());
        }

        /**
         * Supported transactions that do not match the primary amount rule
         * should use the configured fallback provider.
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
                                new ProviderA(
                                        true,
                                        Set.of("FNB")
                                ),
                                new ProviderB(
                                        true,
                                        Set.of("FNB")
                                )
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

                assertTrue(decision.isFallbackUsed());

                assertEquals(
                        "No primary amount rule matched and ProviderA is not selected. Fallback ProviderB engaged.",
                        decision.getReason());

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
         * Routing decisions should record every evaluated rule.
         */
        @Test
        void recordsAppliedRulesInAuditTrail() {

                RoutingEngine engine = new DefaultRoutingEngine(
                        routingConfig(),
                        List.of(
                                supportedFnbRule(),
                                new AmountRoutingRule(1, routingConfig()),
                                new FallbackRule(2)
                        ),
                        List.of(
                                new ProviderA(
                                        true,
                                        Set.of("FNB")
                                ),
                                new ProviderB(
                                        true,
                                        Set.of("FNB")
                                )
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
                        decision.getAppliedRules());
        }

        /**
         * If the primary provider is unavailable,
         * use the fallback provider.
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
                                new ProviderA(
                                        false,
                                        Set.of("FNB")
                                ),
                                new ProviderB(
                                        true,
                                        Set.of("FNB")
                                )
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
                List.of(
                        "BankSupportRule=true",
                        "AmountRoutingRule=true",
                        "FallbackRule=false",
                        "ProviderFailover=true"
                ),
                decision.getAppliedRules());

                assertTrue(decision.isFallbackUsed());

                assertEquals(
                        "ProviderA unavailable or unsupported for bank FNB. Fallback ProviderB engaged.",
                        decision.getReason());
        }

        /**
         * Provider selection should not depend on list order.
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
                                new ProviderB(
                                        true,
                                        Set.of("CAPITEC")
                                ),
                                new ProviderA(
                                        true,
                                        Set.of("FNB")
                                )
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

                assertFalse(decision.isFallbackUsed());

                assertEquals(
                        "Primary policy matched: amount 500 is at or below the configured threshold; ProviderA selected.",
                        decision.getReason());
        }

        /**
         * A bank supported only by the fallback provider must not route
         * through an unsupported primary provider.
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
                                new ProviderA(
                                        true,
                                        Set.of("FNB")
                                ),
                                new ProviderB(
                                        true,
                                        Set.of("CAPITEC")
                                )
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

                assertTrue(decision.isFallbackUsed());

                assertEquals(
                        "ProviderA unavailable or unsupported for bank CAPITEC. Fallback ProviderB engaged.",
                        decision.getReason());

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
         * If neither the primary nor fallback provider can process the bank,
         * no provider should be selected.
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
                                new ProviderA(
                                        false,
                                        Set.of("FNB")
                                ),
                                new ProviderB(
                                        true,
                                        Set.of("CAPITEC")
                                )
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

        private static BankSupportRule supportedFnbRule() {
                return new BankSupportRule(
                        0,
                        routingConfig()
                );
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