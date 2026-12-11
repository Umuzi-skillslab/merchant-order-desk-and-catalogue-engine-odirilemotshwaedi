
package com.paynest.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RoutingConfig {

    private List<String> providerPriority =
            new ArrayList<>(List.of("ProviderA", "ProviderB"));

    private String smallPaymentProviderId = "ProviderB";

    private Map<String, Double> thresholds = new HashMap<>();

    public RoutingConfig() {
        thresholds.put("smallPayment", 1_000.00);

        thresholds.put("risk.medium", 5_000.00);
        thresholds.put("risk.high", 20_000.00);

        thresholds.put("risk.mediumFrequency", 3.0);
        thresholds.put("risk.frequency", 5.0);
        thresholds.put("risk.window.minutes", 10.0);
    }

    public List<String> getProviderPriority() {
        return List.copyOf(providerPriority);
    }

    public void setProviderPriority(List<String> providerPriority) {

        if (providerPriority == null || providerPriority.isEmpty()) {
            throw new IllegalArgumentException(
                    "Provider priority must contain at least one provider.");
        }

        if (providerPriority.stream()
                .anyMatch(id -> id == null || id.isBlank())) {
            throw new IllegalArgumentException(
                    "Provider priority cannot contain blank names.");
        }

        List<String> copy = new ArrayList<>();

        for (String id : providerPriority) {
            boolean duplicate = copy.stream()
                    .anyMatch(existing -> existing.equalsIgnoreCase(id));

            if (duplicate) {
                throw new IllegalArgumentException(
                        "Duplicate provider ID: " + id);
            }

            copy.add(id.trim());
        }

        this.providerPriority = copy;
    }

    public String getSmallPaymentProviderId() {
        return smallPaymentProviderId;
    }

    public void setSmallPaymentProviderId(String providerId) {

        if (providerId == null || providerId.isBlank()) {
            throw new IllegalArgumentException(
                    "Small-payment provider ID is required.");
        }

        this.smallPaymentProviderId = providerId.trim();
    }

    public Map<String, Double> getThresholds() {
        return Map.copyOf(thresholds);
    }

    public void setThresholds(Map<String, Double> thresholds) {

        if (thresholds == null) {
            throw new IllegalArgumentException(
                    "Threshold configuration is required.");
        }

        Map<String, Double> copy = new HashMap<>(thresholds);

        copy.forEach((key, value) -> {
            if (key == null || key.isBlank()
                    || value == null
                    || value < 0
                    || !Double.isFinite(value)) {

                throw new IllegalArgumentException(
                        "Threshold keys must be nonblank and values finite/non-negative.");
            }
        });

        this.thresholds = copy;
    }

    public double threshold(String key, double defaultValue) {
        return thresholds.getOrDefault(key, defaultValue);
    }
}
