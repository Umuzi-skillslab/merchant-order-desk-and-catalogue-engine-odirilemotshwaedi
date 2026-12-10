package com.paynest.providers;

import com.paynest.domain.Transaction;

/**
 * Simulated Provider A implementation.
 * Processing succeeds when the provider is available
 * and a valid transaction is supplied.
 */

public class ProviderA extends BasePaymentProvider {


    public ProviderA(
            boolean available){

        super(available);
    }

    @Override
    public boolean process(Transaction transaction) {
        if (transaction == null
                || transaction.getAmount() == null
                || transaction.getAmount().compareTo(java.math.BigDecimal.ZERO) <= 0
                || !isAvailable()) {
            return false;
        }

        // Provider A integration is represented here by the provider availability check.
        return true;
    }

    @Override
    public boolean supportsBank(String bank) {
        return bank != null && !bank.trim().isEmpty();
    }
}
