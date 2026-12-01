package com.paynest.rules;

import com.paynest.domain.Transaction;

/**
 * Fallback rule evaluated after all primary routing rules.
 */
public class FallbackRule extends AbstractRoutingRule {

    public FallbackRule(int priority) {
        super(priority);
    }

    @Override
    public boolean matches(Transaction transaction) {
        return transaction != null;
    }
}
