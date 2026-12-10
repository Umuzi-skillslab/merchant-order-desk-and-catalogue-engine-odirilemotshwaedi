package com.paynest.rules;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;


/**
 * Checks whether a transaction's bank is supported by any provider.
 */
public class BankSupportRule extends AbstractRoutingRule {

    private final RoutingConfig routingConfig;

    public BankSupportRule(int priority, RoutingConfig routingConfig) {
        super(priority);
        this.routingConfig = routingConfig;
    }

    @Override
    public boolean matches(Transaction transaction) {
        
        if(transaction == null || transaction.getBank() == null){
        return false;
        }

        String bank = transaction.getBank().toUpperCase();

        return routingConfig
            .getProviders()
            .values()
            .stream()
            .anyMatch(provider ->
                    provider.supportedBanks()
                            .contains(bank));
    }


    @Override 
    public RuleType ruleType() {
        return RuleType.BANK_SUPPORT;
    }
}

