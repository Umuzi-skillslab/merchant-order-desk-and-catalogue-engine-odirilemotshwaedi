package com.paynest.routing;

import com.paynest.config.RoutingConfig;
import com.paynest.config.ProviderConfig;
import com.paynest.domain.Transaction;
import com.paynest.providers.ProviderA;
import com.paynest.providers.ProviderB;
import com.paynest.rules.RuleType;
import com.paynest.rules.AmountRoutingRule;
import com.paynest.rules.BankSupportRule;
import com.paynest.rules.RoutingRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that routing rules execute in ascending priority order.
 */
class RoutingPriorityTest {

        /**
         * Lower priority values must execute before higher priority values.
         */
        @Test
        void lowerPriorityRuleEvaluatesFirst() {

                List<String> executionOrder =
                        new ArrayList<>();

                RoutingRule priorityTwoRule =
                        new RoutingRule() {

                        @Override
                        public boolean matches(
                                Transaction transaction) {

                                executionOrder.add("priority2");
                                return false;
                        }

                        @Override
                        public int priority() {
                                return 2;
                        }

                        @Override
                        public RuleType ruleType() {
                                return RuleType.PRIMARY_ROUTE;
                        }
                        };

                RoutingRule priorityOneRule =
                        new RoutingRule() {

                        @Override
                        public boolean matches(
                                Transaction transaction) {

                                executionOrder.add("priority1");
                                return false;
                        }

                        @Override
                        public int priority() {
                                return 1;
                        }

                        @Override
                        public RuleType ruleType() {
                                return RuleType.PRIMARY_ROUTE;
                        }
                        };

                RoutingEngine engine =
                        new DefaultRoutingEngine(
                                routingConfig(),
                                List.of(
                                        priorityTwoRule,
                                        priorityOneRule
                                ),
                                List.of()
                        );

                engine.route(
                        new Transaction(
                                new BigDecimal("500"),
                                "FNB",
                                Instant.now()
                        )
                );

                assertEquals(
                        List.of(
                                "priority1",
                                "priority2"
                        ),
                        executionOrder
                );
        }

        @Test
        void equalPriorityRulesMaintainInsertionOrder() {

                List<String> executionOrder =
                        new ArrayList<>();

                RoutingRule firstRule =
                        new RoutingRule() {

                                @Override
                                public boolean matches(
                                        Transaction transaction) {

                                executionOrder.add("first");
                                return false;
                                }

                                @Override
                                public int priority() {
                                return 1;
                                }

                                @Override
                                public RuleType ruleType() {
                                return RuleType.PRIMARY_ROUTE;
                                }
                        };

                RoutingRule secondRule =
                        new RoutingRule() {

                                @Override
                                public boolean matches(
                                        Transaction transaction) {

                                executionOrder.add("second");
                                return false;
                                }

                                @Override
                                public int priority() {
                                return 1;
                                }

                                @Override
                                public RuleType ruleType() {
                                return RuleType.PRIMARY_ROUTE;
                                }
                        };

                RoutingEngine engine =
                        new DefaultRoutingEngine(
                                routingConfig(),
                                List.of(
                                        firstRule,
                                        secondRule
                                ),
                                List.of()
                        );

                engine.route(
                        new Transaction(
                                new BigDecimal("500"),
                                "FNB",
                                Instant.now()
                        )
                );

                assertEquals(
                        List.of(
                                "first",
                                "second"
                        ),
                        executionOrder);
        }


        @Test
        void equalPriorityRulesSelectProviderUsingInsertionOrder() {

                RoutingConfig config = sharedFnbRoutingConfig();

                RoutingEngine engine = new DefaultRoutingEngine(
                        config,
                        List.of(
                                new AmountRoutingRule(1, config, "ProviderB"),
                                new AmountRoutingRule(1, config, "ProviderA"),
                                new BankSupportRule(0, config)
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

                assertNotNull(decision.getSelectedProvider());

                assertEquals(
                        "ProviderB",
                        decision.getSelectedProvider().providerId()
                );

                assertFalse(decision.isFallbackUsed());

                assertTrue(
                        decision.getReason().contains("AMOUNT_ROUTE:ProviderB")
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