package com.paynest.config;

import java.math.BigDecimal;
import java.util.Set;

public final class RoutingConfig {

    private final BigDecimal amountThreshold;
    private final Set<String> providerABanks;
    private final Set<String> providerBBanks;

    public RoutingConfig(
            BigDecimal amountThreshold,
            Set<String> providerABanks,
            Set<String> providerBBanks) {

        this.amountThreshold = amountThreshold;
        this.providerABanks = Set.copyOf(providerABanks);
        this.providerBBanks = Set.copyOf(providerBBanks);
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
}
