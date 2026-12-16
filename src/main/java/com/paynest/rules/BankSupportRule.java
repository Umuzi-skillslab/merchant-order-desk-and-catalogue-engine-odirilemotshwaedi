package com.paynest.rules;

import com.paynest.routing.RoutingContext;

/** Matches when at least one registered provider supports the transaction bank. */
public class BankSupportRule extends AbstractRoutingRule {

    public BankSupportRule(int priority) {
        super(priority);
    }

    @Override
    public boolean matches(RoutingContext context) {
        
        return context != null && context.bankSupported();
    }

    @Override
    public RoutingRuleType ruleType() {
        return RoutingRuleType.BANK_SUPPORT;
    }
}
