package com.paynest.rules;

import com.paynest.domain.Transaction;

/**
 * Matches when a valid transaction requires fallback routing.
 *
 * The routing engine evaluates this rule only after
 * all primary routing candidates have been exhausted.
 */
public class FallbackRule extends AbstractRoutingRule {

    public FallbackRule(int priority) {
        super(priority);
    }

    @Override
    public boolean matches(Transaction transaction) {

        return transaction != null
                && transaction.getBank() != null
                && !transaction.getBank().isBlank()
                && transaction.getAmount() != null
                && transaction.getAmount().signum() > 0;
    }

    @Override
    public RuleType ruleType() {
        return RuleType.FALLBACK;
    }

    @Override
    public String ruleId() {
        return "FALLBACK_RULE";
    }
}