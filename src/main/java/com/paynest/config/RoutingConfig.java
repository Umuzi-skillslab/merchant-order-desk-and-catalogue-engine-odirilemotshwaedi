package com.paynest.config;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Central policy configuration for provider ordering and routing/risk thresholds. */
public class RoutingConfig {

    private List<String> providerPriority =
            new ArrayList<>(List.of("ProviderA", "ProviderB"));
    private String smallPaymentProviderId = "ProviderB";
    private Map<String, BigDecimal> thresholds = new HashMap<>();

    public RoutingConfig() {
        thresholds.put("smallPayment", new BigDecimal("1000.00"));
        thresholds.put("risk.medium", new BigDecimal("5000.00"));
        thresholds.put("risk.high", new BigDecimal("20000.00"));
        thresholds.put("risk.mediumFrequency", BigDecimal.valueOf(3));
        thresholds.put("risk.frequency", BigDecimal.valueOf(5));
        thresholds.put("risk.window.minutes", BigDecimal.valueOf(10));
    }

    public List<String> getProviderPriority() {
        
        return List.copyOf(providerPriority);
    }

    public void setProviderPriority(List<String> providerPriority) {
        if (providerPriority == null 
                || providerPriority.isEmpty()
                || providerPriority.stream().anyMatch(id -> id == null 
                || id.isBlank())) {

            throw new IllegalArgumentException("Provider priority must contain nonblank provider IDs.");
        }
        
        List<String> copy = new ArrayList<>();

        for (String id : providerPriority) {

            String normalized = id.trim();

            if (copy.stream().anyMatch(existing -> existing.equalsIgnoreCase(normalized))) {

                throw new IllegalArgumentException("Duplicate provider ID: " + normalized);
            }
            copy.add(normalized);
        }

        this.providerPriority = copy;
    }

    public String getSmallPaymentProviderId() {

        return smallPaymentProviderId;
    }

    public void setSmallPaymentProviderId(String providerId) {
        if (providerId == null || providerId.isBlank()) {

            throw new IllegalArgumentException("Small-payment provider ID is required.");
        }

        this.smallPaymentProviderId = providerId.trim();
    }

    public Map<String, BigDecimal> getThresholds() {
        return Map.copyOf(thresholds);
    }

    public void setThresholds(Map<String, BigDecimal> thresholds) {

        if (thresholds == null) {

            throw new IllegalArgumentException("Threshold configuration is required.");
        }

        Map<String, BigDecimal> copy = new HashMap<>(thresholds);

        copy.forEach((key, value) -> {

            if (key == null 
                || key.isBlank() 
                || value == null 
                || value.signum() < 0) {

                throw new IllegalArgumentException("Threshold keys must be nonblank and values non-negative.");
            }
        });
        this.thresholds = copy;
    }

    public BigDecimal threshold(String key, BigDecimal defaultValue) {


        return thresholds.getOrDefault(key, defaultValue);
    }

    /** Integer policy values (frequency and window length) are stored as decimal config values. */
    public int integerThreshold(String key, int defaultValue) {

        return threshold(key, BigDecimal.valueOf(defaultValue)).intValueExact();
    }

    public long longThreshold(String key, long defaultValue) {

        return threshold(key, BigDecimal.valueOf(defaultValue)).longValueExact();
    }
}
