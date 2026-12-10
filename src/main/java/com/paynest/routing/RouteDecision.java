package com.paynest.routing;

import com.paynest.providers.PaymentProvider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of a routing decision: which provider was chosen and why (Capstone 3 skeleton).
 */
public class RouteDecision {

    private final PaymentProvider selectedProvider;
    private final String reason;
    private final List<String> appliedRules;
    private final List<String> providerChecks;
    private final String fallbackAction;
    private final boolean fallbackUsed;

    public RouteDecision(
            PaymentProvider selectedProvider,
            String reason,
            List<String> appliedRules,
            boolean fallbackUsed) {

        this(
                selectedProvider,
                reason,
                appliedRules,
                List.of(),
                fallbackUsed
                        ? "used (provider unspecified)"
                        : "not-used",
                fallbackUsed);
    }

    public RouteDecision(
            PaymentProvider selectedProvider,
            String reason,
            List<String> appliedRules,
            List<String> providerChecks,
            String fallbackAction,
            boolean fallbackUsed) {

        this.selectedProvider = selectedProvider;
        this.reason = reason;
        this.appliedRules = appliedRules != null
                ? new ArrayList<>(appliedRules)
                : new ArrayList<>();
        this.providerChecks = providerChecks != null
                ? new ArrayList<>(providerChecks)
                : new ArrayList<>();
        this.fallbackAction = fallbackAction;
        this.fallbackUsed = fallbackUsed;
    }

    public PaymentProvider getSelectedProvider() {
        return selectedProvider;
    }

    public String getReason() {
        return reason;
    }

    public List<String> getAppliedRules() {
        return Collections.unmodifiableList(appliedRules);
    }

    public List<String> getProviderChecks() {
        return Collections.unmodifiableList(providerChecks);
    }

    public String getFallbackAction() {
        return fallbackAction;
    }

    public boolean isFallbackUsed() {
        return fallbackUsed;
    }
}
