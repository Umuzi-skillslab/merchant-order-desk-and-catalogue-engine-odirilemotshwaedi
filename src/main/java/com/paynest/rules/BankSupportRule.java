package com.paynest.rules;

import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;
import java.util.List;

/** Matches when at least one configured processor accepts the transaction bank. */
public class BankSupportRule extends AbstractRoutingRule {

    private List<PaymentProvider> providers;

    public BankSupportRule(int priority) {

        this(priority, List.of()); 
    }

    public BankSupportRule(int priority, List<PaymentProvider> providers) { 

        super(priority); 
        setProviders(providers);
    }
    
    public void setProviders(List<PaymentProvider> providers) {
        
        if (providers == null) {
            throw new IllegalArgumentException(
                    "Providers are required.");
        }

        this.providers = List.copyOf(providers); 
    }

    @Override public boolean matches(Transaction transaction) {
        
        return transaction != null 
            && providers.stream().anyMatch(paymentProvider ->     paymentProvider.supportsBank(transaction.getBank()));
    }
}
