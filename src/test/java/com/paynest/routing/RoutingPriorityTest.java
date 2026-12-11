
package com.paynest.routing;

import com.paynest.domain.Transaction;
import com.paynest.rules.RoutingRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoutingPriorityTest {

        private static final Instant TEST_TIMESTAMP =
                Instant.parse("2026-12-11T10:00:00Z");

        @Test
        void lowerPriorityRuleEvaluatesFirst() {

                List<String> executionOrder = new ArrayList<>();

                RoutingRule priorityTwo =
                        rule(2, "priority2", executionOrder);

                RoutingRule priorityOne =
                        rule(1, "priority1", executionOrder);

                RoutingEngine engine =
                        new DefaultRoutingEngine(
                                List.of(priorityTwo, priorityOne),
                                List.of());

                engine.route(transaction());

                assertEquals(
                        List.of("priority1", "priority2"),
                        executionOrder);
        }

        @Test
        void equalPriorityRulesMaintainInsertionOrder() {

                List<String> executionOrder = new ArrayList<>();

                RoutingRule first =
                        rule(1, "first", executionOrder);

                RoutingRule second =
                        rule(1, "second", executionOrder);

                RoutingEngine engine =
                        new DefaultRoutingEngine(
                                List.of(first, second),
                                List.of());

                engine.route(transaction());

                assertEquals(
                        List.of("first", "second"),
                        executionOrder);
        }

        private static RoutingRule rule(
                int priority,
                String name,
                List<String> executionOrder) {

                return new RoutingRule() {

                @Override
                public boolean matches(Transaction transaction) {

                        executionOrder.add(name);
                        return false;
                }

                @Override
                public int priority() {

                        return priority;
                }
                };
        }

        private static Transaction transaction() {

                return new Transaction(
                        new BigDecimal("500"),
                        "FNB",
                        TEST_TIMESTAMP);
        }
}
