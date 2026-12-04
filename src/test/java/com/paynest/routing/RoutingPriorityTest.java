package com.paynest.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.paynest.domain.Transaction;
import com.paynest.rules.RoutingRule;

/**
 * Unit tests for the DefaultRoutingEngine class.
 * These tests cover various routing scenarios to ensure that the routing engine
 * behaves as expected based on transaction attributes and routing rules.
 */

public class RoutingPriorityTest {
    /**
     * Verifies that routing rules are evaluated in ascending
     * priority order. Lower priority values must execute first.
     */
    @Test
    void lowerPriorityRuleEvaluatesFirst() {

        List<String> executionOrder = new ArrayList<>();

        // Create a routing rule with a higher priority value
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

        // Create a routing rule with a lower priority value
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

        // Create a routing engine with the rules in reverse order
        RoutingEngine engine = new DefaultRoutingEngine(
                List.of(priorityTwoRule, priorityOneRule),
                List.of()
        );

        // Execute a routing decision to trigger rule evaluation
        engine.route(
                new Transaction(
                        new BigDecimal("500"),
                        "FNB",
                        Instant.now()
                )
        );

        // Verify that the rules were evaluated in ascending priority order
        assertEquals(
                List.of("priority1", "priority2"),
                executionOrder
        );
    }
}
