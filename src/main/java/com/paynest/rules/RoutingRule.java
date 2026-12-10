package com.paynest.rules;

import com.paynest.domain.Transaction;

/**
 * A rule that may influence which payment provider is selected (Capstone 3).
 */
public interface RoutingRule {

    /**
     * @param transaction the transaction being routed
     * @return true if this rule applies to the transaction
     */
    boolean matches(Transaction transaction);

    /**
     * Lower numbers typically mean higher priority (students define policy).
     *
     * @return priority value for ordering rules
     */
    int priority();

    /**
     * @return the type of this rule
     */
    RuleType ruleType();

    /**
     * Stable identifier for audit and tie-breaking.
     */
    default String ruleId() {
        return getClass().getSimpleName();
    }

    /**
     * Provider nominated by this rule.
     * Rules that do not nominate providers return null.
     */
    default String candidateProviderId() {
        return null;
    }
}
