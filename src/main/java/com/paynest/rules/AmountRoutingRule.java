package com.paynest.rules;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;

/**
 * Routes transactions according to configured amount thresholds.
 */
public class AmountRoutingRule extends AbstractRoutingRule {

    private final RoutingConfig routingConfig;
    private final String providerId;

    public AmountRoutingRule(
            int priority, 
            RoutingConfig routingConfig) {
        this(
            priority, 
            routingConfig,
            routingConfig.getPrimaryProviderId());
    }
    
    public AmountRoutingRule(
            int priority, 
            RoutingConfig routingConfig,
            String providerId) {

        super(priority);

        if (routingConfig == null || providerId == null
                || providerId.isBlank()) {
            throw new IllegalArgumentException(
                    "Routing configuration and provider ID are required.");
        }
        this.routingConfig = routingConfig;
        this.providerId = providerId;
    }

    @Override
    public boolean matches(Transaction transaction) {

        return transaction != null
                && transaction.getAmount() != null
                && transaction.getAmount().compareTo(
                        routingConfig.getAmountThreshold()) <= 0;
    }

    @Override
    public RuleType ruleType() {
        return RuleType.PRIMARY_ROUTE;
    }

    @Override
    public String candidateProviderId() {
        return providerId;
    }

    @Override
    public String ruleId() {
        return "AMOUNT_ROUTE:" + providerId;
    }
}
