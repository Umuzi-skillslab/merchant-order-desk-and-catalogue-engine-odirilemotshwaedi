
package com.paynest.routing;

import com.paynest.providers.PaymentProvider;

/**
 * Logs routing outcomes for audit purposes.
 */
public class DecisionLogger {

    public void log(RouteDecision decision) {

        if (decision == null) {
            throw new IllegalArgumentException(
                    "Route decision is required.");
        }

        PaymentProvider provider =
                decision.getSelectedProvider();

        String providerName =
                provider != null
                        ? provider.providerId()
                        : "NONE";

        System.out.printf(
                "[RouteDecision] provider=%s rules=%s "
                        + "providerChecks=%s fallbackAttempted=%s "
                        + "fallbackOutcome=%s fallbackUsed=%s "
                        + "fallbackAction=%s reason=%s%n",
                providerName,
                decision.getAppliedRules(),
                decision.getProviderChecks(),
                decision.isFallbackAttempted(),
                decision.getFallbackOutcome(),
                decision.isFallbackUsed(),
                decision.getFallbackAction(),
                decision.getReason()
        );
    }
}
