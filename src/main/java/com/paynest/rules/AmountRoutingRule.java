package com.paynest.rules;

import java.math.BigDecimal;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;

/** Matches small-value transactions so the configured first rail is preferred. */
public class AmountRoutingRule extends AbstractRoutingRule {

    private final RoutingConfig routingConfig;

    public AmountRoutingRule(int priority) { 

        this(priority, new RoutingConfig()); 
    }

    public AmountRoutingRule(int priority, RoutingConfig config) { 
        
        super(priority); 
        
        if (config == null) {
            throw new IllegalArgumentException("RoutingConfig is required.");
        }

        this.routingConfig = config; 
    }

    @Override public boolean matches(Transaction transaction) {
        
        return transaction != null
                && transaction.getAmount().compareTo(
                        BigDecimal.valueOf(routingConfig.threshold("smallPayment", 1_000.00))) <= 0;
    }
}
