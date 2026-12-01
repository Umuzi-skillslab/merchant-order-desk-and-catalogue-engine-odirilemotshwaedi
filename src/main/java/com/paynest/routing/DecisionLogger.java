package com.paynest.routing;

import com.paynest.providers.PaymentProvider;

/**
 * Logs routing outcomes for audit purposes.
 */
public class DecisionLogger {

    public void log(RouteDecision decision) {

        PaymentProvider provider =
                decision.getSelectedProvider();

        String providerName =
                provider != null
                        ? provider.getClass().getSimpleName()
                        : "NONE";

        System.out.printf(
                "[RouteDecision] provider=%s rules=%s fallback=%s reason=%s%n",
                providerName,
                decision.getAppliedRules(),
                decision.isFallbackUsed(),
                decision.getReason()
        );
    }
}
