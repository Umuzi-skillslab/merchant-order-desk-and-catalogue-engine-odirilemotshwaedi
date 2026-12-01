package com.paynest.providers;

import com.paynest.domain.Transaction;

/**
 * Base implementation shared by payment providers.
 * Maintains provider availability state and common behaviour.
 */


public abstract class BasePaymentProvider implements PaymentProvider {

    private boolean available;

    protected BasePaymentProvider(boolean available){
        this.available = available;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available){
        this.available = available;
    }

    @Override
    public abstract boolean process(Transaction transaction);
}
