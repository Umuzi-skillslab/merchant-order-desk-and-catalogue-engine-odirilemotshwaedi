package com.paynest.routing;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;

import java.util.List;
import java.util.Objects;

/** Shared decision-scoped inputs made available to every routing rule. */
public final class RoutingContext {

    private final Transaction transaction;
    private final List<PaymentProvider> providers;
    private final RoutingConfig config;
    private PaymentProvider preferredProvider;
    private String preferredProviderId;
    private Boolean bankSupportDecision;

    public RoutingContext(
            Transaction transaction, 
            List<PaymentProvider> providers,
            RoutingConfig config) {

        this.transaction = Objects.requireNonNull(transaction, "Transaction is required.");
        this.providers = List.copyOf(Objects.requireNonNull(providers, "Providers are required."));
        this.config = Objects.requireNonNull(config, "RoutingConfig is required.");
    }

    public Transaction transaction() { 
        
        return transaction; 
    }

    public List<PaymentProvider> providers() { 
        
        return providers; 
    
    }
    public RoutingConfig config() { 
        
        return config; 
    }

    public PaymentProvider preferredProvider() { 
        
        return preferredProvider; 
    }

    public String preferredProviderId() { 
        
        return preferredProviderId; 
    }

    /** Stores the result returned by BankSupportRule for downstream rules. */
    public void recordBankSupportDecision(boolean supported) {

        this.bankSupportDecision = supported;
    }

    /** Set after AmountRoutingRule has been evaluated, before fallback rules run. */
    public void selectPreferredProvider(String providerId) {

        this.preferredProviderId = providerId;
        this.preferredProvider = providers.stream()
                .filter(provider -> provider.getProviderId().equalsIgnoreCase(providerId))
                .findFirst().orElse(null);
    }

    public boolean bankSupported() {

        return providers.stream()
            .anyMatch(provider ->
                provider.supportsBank(transaction.getBank()));
    }

    public boolean isEligible(PaymentProvider provider) {

        return provider != null 
            && provider.isAvailable()
            && provider.supportsBank(transaction.getBank());
    }

    public boolean fallbackEligible() {

        boolean supported = bankSupportDecision == null 
                ? bankSupported() 
                : bankSupportDecision;

        if (!supported || isEligible(preferredProvider)) {

            return false;
        }
        
        return providers.stream().anyMatch(provider ->
                provider != preferredProvider && isEligible(provider));
    }
}
