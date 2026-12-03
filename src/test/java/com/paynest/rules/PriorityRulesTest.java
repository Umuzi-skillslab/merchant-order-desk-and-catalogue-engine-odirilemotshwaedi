package com.paynest.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.paynest.domain.Transaction;
import com.paynest.routing.DefaultRoutingEngine;
import com.paynest.routing.RoutingEngine;

public class PriorityRulesTest {
    /**
     * Verifies that routing rules are evaluated in ascending
     * priority order. Lower priority values must execute first.
     */
    @Test
    void lowerPriorityRuleEvaluatesFirst() {

        List<String> executionOrder = new ArrayList<>();

        RoutingRule priorityTwoRule = new RoutingRule() {

            @Override
            public boolean matches(Transaction transaction) {
                executionOrder.add("priority2");
                return false;
            }

            @Override
            public int priority() {
                return 2;
            }
        };

        RoutingRule priorityOneRule = new RoutingRule() {

            @Override
            public boolean matches(Transaction transaction) {
                executionOrder.add("priority1");
                return false;
            }

            @Override
            public int priority() {
                return 1;
            }
        };

        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(priorityTwoRule, priorityOneRule),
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
                List.of("priority1", "priority2"),
                executionOrder
        );
    }
}
