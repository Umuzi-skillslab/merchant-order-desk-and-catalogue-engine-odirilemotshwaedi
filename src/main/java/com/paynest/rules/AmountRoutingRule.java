package com.paynest.rules;

import com.paynest.routing.RoutingContext;

/** Matches transactions at or below the configured small-payment threshold. */
public class AmountRoutingRule extends AbstractRoutingRule {

    public AmountRoutingRule(int priority) {
        super(priority);
    }

    @Override
    public boolean matches(RoutingContext context) {

        return context != null 
            && context.transaction().getAmount()
                .compareTo(context.config().threshold("smallPayment", new java.math.BigDecimal("1000.00"))) <= 0;
    }

    @Override
    public RoutingRuleType ruleType() {
        return RoutingRuleType.AMOUNT;
    }
}
