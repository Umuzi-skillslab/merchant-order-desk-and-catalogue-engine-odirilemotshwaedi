package com.paynest.config;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Immutable routing configuration.
 */
public final class RoutingConfig {

    private final BigDecimal amountThreshold;
    private final Set<String> providerABanks;
    private final Set<String> providerBBanks;
    private final Set<String> providerCBanks;

    public RoutingConfig(
            BigDecimal amountThreshold,
            Set<String> providerABanks,
            Set<String> providerBBanks,
            Set<String> providerCBanks) {

        this.amountThreshold = amountThreshold;

        this.providerABanks = Collections.unmodifiableSet(
                new HashSet<>(providerABanks));

        this.providerBBanks = Collections.unmodifiableSet(
                new HashSet<>(providerBBanks));

        this.providerCBanks = Collections.unmodifiableSet(
                new HashSet<>(providerCBanks));
    }

    public BigDecimal getAmountThreshold() {
        return amountThreshold;
    }

    public Set<String> getProviderABanks() {
        return providerABanks;
    }

    public Set<String> getProviderBBanks() {
        return providerBBanks;
    }

    public Set<String> getProviderCBanks() {
        return providerCBanks;
    }
}