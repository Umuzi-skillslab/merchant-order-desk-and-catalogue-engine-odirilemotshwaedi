package com.paynest.providers;

import com.paynest.domain.Transaction;

/**
 * Simulated Provider B implementation.
 * Processing succeeds when the provider is available
 * and a valid transaction is supplied.
 */

public class ProviderB extends BasePaymentProvider {

    public ProviderB(
            boolean available){
        super(available);
    }

    @Override
    public boolean process(Transaction transaction) {
        if (transaction == null
                || transaction.getAmount() == null
                || transaction.getAmount().compareTo(java.math.BigDecimal.ZERO) <= 0
                || !isAvailable()){
            return false;
        }

        // Provider B integration is represented here by the provider availability check.
        return true;
    }
}