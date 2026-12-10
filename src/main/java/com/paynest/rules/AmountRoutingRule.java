package com.paynest.rules;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;

/**
 * Routes transactions according to configured amount thresholds.
 */
public class AmountRoutingRule extends AbstractRoutingRule {

    private final RoutingConfig routingConfig;

    public AmountRoutingRule(int priority, RoutingConfig routingConfig) {
        super(priority);
        this.routingConfig = routingConfig;
    }

    @Override
    public boolean matches(Transaction transaction) {

        return transaction != null && transaction.getAmount().compareTo(routingConfig.getAmountThreshold()) <= 0;
    }

    @Override
    public RuleType ruleType() {
        return RuleType.PRIMARY_ROUTE;
    }
}
