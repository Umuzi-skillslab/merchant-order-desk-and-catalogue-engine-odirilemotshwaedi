package com.paynest.routing;

import com.paynest.providers.PaymentProvider;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
public class RouteDecision {

    private final PaymentProvider selectedProvider; 
    private final String reason; 
    private final List<String> appliedRules; 
    private final boolean fallbackUsed;
    private final String decisionId;
    private final Instant transactionTimestamp;

    public RouteDecision(
            PaymentProvider selectedProvider,
            String reason,
            List<String> appliedRules,
            boolean fallbackUsed) {
                
        this(selectedProvider, reason, appliedRules, fallbackUsed,
                UUID.randomUUID().toString(), null);
    }

    public RouteDecision(
            PaymentProvider selectedProvider,
            String reason, 
            List<String> appliedRules, 
            boolean fallbackUsed,
            String decisionId,
            Instant transactionTimestamp) {

        if (decisionId == null || decisionId.isBlank()) {
            throw new IllegalArgumentException("Decision identifier is required.");
        }
        this.selectedProvider = selectedProvider;
        this.reason = reason;
        this.appliedRules = appliedRules == null
                ? new ArrayList<>() : new ArrayList<>(appliedRules);
        this.fallbackUsed = fallbackUsed;
        this.decisionId = decisionId;
        this.transactionTimestamp = transactionTimestamp;
    }

    public PaymentProvider getSelectedProvider(){

        return selectedProvider;
    } 
    
    public String getReason() {

        return reason;
    }

    public List<String> getAppliedRules() {

        return Collections.unmodifiableList(appliedRules);
    } 
    
    public boolean isFallbackUsed() {

        return fallbackUsed;
    }

    public String getDecisionId() {
        return decisionId;
    }

    public Instant getTransactionTimestamp() {
        return transactionTimestamp;
    }
}
