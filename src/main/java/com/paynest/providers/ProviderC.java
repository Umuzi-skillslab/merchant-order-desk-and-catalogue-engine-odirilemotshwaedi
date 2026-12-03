package com.paynest.providers;

import com.paynest.domain.Transaction;

/**
 * Simulated Provider C implementation.
 * Processing succeeds when the provider is available
 * and a valid transaction is supplied.
 */

public class ProviderC extends BasePaymentProvider {
    
    public ProviderC(boolean available) {
        super(available);
    }

    @Override 
    public boolean process(Transaction transaction) {
        if (transaction == null || !isAvailable()){
            return false;
        }

        // Provider C integration is represented here by the provider availability check.
        return true;
    }
}
