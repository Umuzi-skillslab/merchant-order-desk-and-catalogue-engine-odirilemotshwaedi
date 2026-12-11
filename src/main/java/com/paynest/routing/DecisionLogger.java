
package com.paynest.routing;

public class DecisionLogger {

        public void log(RouteDecision decision) {

                if (decision == null) {
                        throw new IllegalArgumentException("Route decision is required.");
                }

                String providerId = decision.getSelectedProvider() == null
                        ? "NONE"
                        : decision.getSelectedProvider().getProviderId();

                System.out.println("[RouteDecision]");
                System.out.println("reason=" + decision.getReason());
                System.out.println("provider=" + providerId);
                System.out.println("fallbackUsed=" + decision.isFallbackUsed());

                decision.getAppliedRules().forEach(
                        item -> System.out.println("audit: " + item));
        }
}
