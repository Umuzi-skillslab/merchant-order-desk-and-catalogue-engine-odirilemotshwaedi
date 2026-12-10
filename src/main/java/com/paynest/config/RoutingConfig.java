package com.paynest.config;

import java.math.BigDecimal;
import java.util.Map;

public final class RoutingConfig {

    private final BigDecimal amountThreshold;
    private final Map<String, ProviderConfig> providers;
    
    private final String primaryProviderId;
    private final String fallbackProviderId;

    public RoutingConfig(
            BigDecimal amountThreshold,
            String primaryProviderId,
            String fallbackProviderId,
            Map<String, ProviderConfig> providers) {

        if (amountThreshold == null) {
            throw new IllegalArgumentException(
                    "Amount threshold is required.");
        }

        if (primaryProviderId == null
                || primaryProviderId.isBlank()) {

            throw new IllegalArgumentException(
                    "Primary provider id is required.");
        }

        if (fallbackProviderId == null
                || fallbackProviderId.isBlank()) {

            throw new IllegalArgumentException(
                    "Fallback provider id is required.");
        }

        if (providers == null || providers.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one provider configuration is required.");
        }

        this.amountThreshold = amountThreshold;
        this.primaryProviderId = primaryProviderId;
        this.fallbackProviderId = fallbackProviderId;
        this.providers = Map.copyOf(providers);
    }

    public BigDecimal getAmountThreshold() {
        return amountThreshold;
    }

    public String getPrimaryProviderId() {
        return primaryProviderId;
    }

    public String getFallbackProviderId() {
        return fallbackProviderId;
    }

    public Map<String, ProviderConfig> getProviders() {
        return providers;
    }

    public ProviderConfig providerConfig(String providerId) {
        return providers.get(providerId);
    }
}
