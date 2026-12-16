package com.paynest.rules;

import com.paynest.routing.RoutingContext;

public interface RoutingRule {

    /**
     * @param transaction the transaction being routed
     * @return true if this rule applies to the transaction
     */
    boolean matches(RoutingContext routingContext);

    /**
     * Lower numbers typically mean higher priority (students define policy).
     *
     * @return priority value for ordering rules
     */
    int priority();

    /**
     * Stable identifier for audit and tie-breaking.
     */
    default String ruleName() {

        Class<?> ruleClass = getClass();
        while (ruleClass.isAnonymousClass()) {
            ruleClass = ruleClass.getSuperclass();
        }
        return ruleClass.getSimpleName();
    }

    default RoutingRuleType ruleType() {
        return RoutingRuleType.GENERAL;
    }
}
