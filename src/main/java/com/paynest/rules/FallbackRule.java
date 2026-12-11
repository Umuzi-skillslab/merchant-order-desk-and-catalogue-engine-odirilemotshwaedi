package com.paynest.rules;

import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;

import java.util.List;

public class FallbackRule extends AbstractRoutingRule {

    private List<PaymentProvider> providers;

    public FallbackRule(int priority) {
        this(priority, List.of());
    }

    public FallbackRule(
            int priority,
            List<PaymentProvider> providers) {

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

    @Override
    public boolean matches(Transaction transaction) {

        if (transaction == null || providers.size() < 2) {
            return false;
        }

        PaymentProvider preferred = providers.get(0);

        boolean preferredCanRoute =
                preferred.isAvailable()
                        && preferred.supportsBank(transaction.getBank());

        if (preferredCanRoute) {
            return false;
        }

        return providers.stream()
                .skip(1)
                .anyMatch(provider ->
                        provider.isAvailable()
                                && provider.supportsBank(transaction.getBank()));
    }
}
