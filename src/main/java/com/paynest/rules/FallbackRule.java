package com.paynest.rules;

import com.paynest.domain.Transaction;

/**
 * Matches when no primary routing rule qualified.
 */

public class FallbackRule extends AbstractRoutingRule {

    public FallbackRule(int priority) {
        super(priority);
    }

    @Override
    public boolean matches(Transaction transaction) {
        //return true;
        return transaction != null
                && transaction.getBank() != null
                && transaction.getAmount() != null;
    }

    @Override 
    public RuleType ruleType() {
        return RuleType.FALLBACK;
    }
}
