package com.paynest.providers;

import com.paynest.domain.Transaction;

/**
 * External payment rail / PSP abstraction (Capstone 3 — students implement integration).
 */
public interface PaymentProvider {

    /**
     * Attempts to process the transaction through this provider.
     *
     * @param transaction the transaction to process
     * @return true if processing succeeded (placeholder contract)
     */
    boolean process(Transaction transaction);

    /**
     * @return true if this provider is currently available for routing
     */
    boolean isAvailable();

    /**
     * Stable provider identifier for routing policy and audit output.
     * Concrete providers may override this; custom implementations default
     * to their class name.
     */
    default String providerId() {
        return getClass().getSimpleName();
    }

    /**
     * @param bank the bank to check
     * @return true if this provider supports the given bank
     */
    boolean supportsBank(String bank);
}
