package com.paynest.rules;

import com.paynest.routing.RoutingContext;

/** Matches only when the bank is supported and an eligible alternative exists. */
public class FallbackRule extends AbstractRoutingRule {

    public FallbackRule(int priority) {
        
        super(priority);
    }

    @Override
    public boolean matches(RoutingContext context) {

        return context != null && context.fallbackEligible();
    }

    @Override
    public RoutingRuleType ruleType() {
        return RoutingRuleType.FALLBACK;
    }
}
