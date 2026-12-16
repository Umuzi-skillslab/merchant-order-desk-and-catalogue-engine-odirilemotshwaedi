package com.paynest.routing;

import com.paynest.providers.PaymentProvider;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class RouteDecision {

    private final PaymentProvider selectedProvider; 
    private final String reason; 
    private final List<String> appliedRules; 
    private final boolean fallbackUsed;

    public RouteDecision(
            PaymentProvider selectedProvider,
            String reason, 
            List<String> appliedRules, 
            boolean fallbackUsed) {

        this.selectedProvider=selectedProvider; 
        this.reason=reason; 
        this.appliedRules = appliedRules == null 
            ? new ArrayList<>()
            : new ArrayList<>(appliedRules); 
        this.fallbackUsed=fallbackUsed;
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
}
