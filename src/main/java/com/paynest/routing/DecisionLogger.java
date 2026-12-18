package com.paynest.routing;

import java.util.stream.Collectors;

/** Emits one compact, identifiable log record per routing decision. */
public class DecisionLogger {

        public void log(RouteDecision decision) {
                
                if (decision == null) {

                        throw new IllegalArgumentException("Route decision is required.");
                }

                String providerId = decision.getSelectedProvider() == null
                        ? "NONE" : decision.getSelectedProvider().getProviderId();

                String rules = decision.getAppliedRules().stream()
                        .map(value -> value
                        .replace("\\", "\\\\")
                        .replace("\"", "\\\""))
                        .collect(Collectors.joining(";"));

                String reason = decision.getReason()
                        .replace("\\", "\\\\")
                        .replace("\"", "\\\"");

                System.out.println("[RouteDecision] decisionId = " + decision.getDecisionId()
                        + " transactionTimestamp = " + decision.getTransactionTimestamp()
                        + " provider = " + providerId
                        + " fallbackUsed = " + decision.isFallbackUsed()
                        + " reason = \"" + reason + "\""
                        + " audit = \"" + rules + "\"");
        }
}
