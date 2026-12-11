package com.paynest.rules;

import com.paynest.domain.Transaction;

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
     * Stable identifier for audit and tie-breaking.
     */
    default String ruleName() {

         return getClass().getSimpleName(); 
    }
}
