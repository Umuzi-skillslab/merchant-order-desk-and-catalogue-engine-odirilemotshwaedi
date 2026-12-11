
package com.paynest.providers;

import com.paynest.domain.Transaction;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Shared simulation for upstream payment processors.
 *
 * No real payment is submitted and no funds are transferred.
 * Processing returns false when the provider is unavailable,
 * the transaction is null, or the bank is unsupported.
 */
public abstract class BasePaymentProvider implements PaymentProvider {

    private final Set<String> supportedBanks;

    private volatile boolean available = true;

    protected BasePaymentProvider(Set<String> supportedBanks) {

        if (supportedBanks == null || supportedBanks.isEmpty()
                || supportedBanks.stream().anyMatch(
                        bank -> bank == null || bank.isBlank())) {

            throw new IllegalArgumentException(
                    "Supported banks must be provided.");
        }

        this.supportedBanks = supportedBanks.stream()
                .map(bank -> bank.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    /**
     * Simulates an operational availability change.
     */
    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public boolean supportsBank(String bank) {

        return bank != null
                && supportedBanks.contains(
                        bank.trim().toUpperCase(Locale.ROOT));
    }

    /**
     * Simulated processing outcome.
     *
     * @return false when unavailable, null, or bank-ineligible;
     *         true when the simulated provider accepts the attempt.
     */
    @Override
    public boolean process(Transaction transaction) {

        return transaction != null
                && isAvailable()
                && transaction.getAmount() != null
                && transaction.getAmount().signum() > 0
                && supportsBank(transaction.getBank());
    }
}
