package com.paynest.routing;

import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;
import com.paynest.rules.AmountRoutingRule;
import com.paynest.rules.BankSupportRule;
import com.paynest.rules.RoutingRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Conflict policy:
 * Routing decisions are derived from matched rules
 * evaluated in ascending priority order.
 */

public class DefaultRoutingEngine implements RoutingEngine {

    private final List<RoutingRule> rules;
    private final List<PaymentProvider> providers;

    public DefaultRoutingEngine(
            List<RoutingRule> rules,
            List<PaymentProvider> providers) {

        this.rules = new ArrayList<>(rules);
        this.providers = new ArrayList<>(providers);
    }

    @Override
    public RouteDecision route(Transaction transaction) {

        List<RoutingRule> sortedRules = new ArrayList<>(rules);

        sortedRules.sort(
                Comparator.comparingInt(RoutingRule::priority));

        List<String> appliedRules = new ArrayList<>();

        boolean bankSupported = false;
        boolean amountRuleMatched = false;

        for (RoutingRule rule : sortedRules) {

            if (rule.matches(transaction)) {

                appliedRules.add(
                        rule.getClass().getSimpleName());

                if (rule instanceof BankSupportRule) {
                    bankSupported = true;
                }

                if (rule instanceof AmountRoutingRule) {
                    amountRuleMatched = true;
                }
            }
        }

        /*
         * Unsupported bank:
         * No provider selected.
         * Fallback must not be used.
         */
        if (!bankSupported) {

            return new RouteDecision(
                    null,
                    "Bank '" + transaction.getBank()
                            + "' is not supported by any provider.",
                    appliedRules,
                    false
            );
        }

        PaymentProvider providerA =
                providers.size() > 0
                        ? providers.get(0)
                        : null;

        PaymentProvider providerB =
                providers.size() > 1
                        ? providers.get(1)
                        : null;

        PaymentProvider providerC =
                providers.size() > 2
                        ? providers.get(2)
                        : null;

        /*
         * Primary routing policy:
         * Amount rule match -> ProviderA
         * Otherwise -> fallback to ProviderB
         * If ProviderA and providerB are unavailable -> fallback to ProviderC
         * If no provider is available -> no provider selected
         */

        if (amountRuleMatched) {

            if (providerA != null
                    && providerA.isAvailable()) {
                System.out.println("ProviderA is available and selected for processing.");
                return new RouteDecision(
                        providerA,
                        "ProviderA selected because the transaction matched the configured amount-routing rule.",
                        appliedRules,
                        false
                );
            }

            if (providerB != null
                    && providerB.isAvailable()) {
                return new RouteDecision(
                        providerB,
                        "ProviderA unavailable. Fallback ProviderB engaged.",
                        appliedRules,
                        true
                );
            }

            if (providerC != null && providerC.isAvailable()) {
                return new RouteDecision(
                        providerC,
                        "ProviderA and ProviderB unavailable. Fallback ProviderC engaged.",
                        appliedRules,
                        true
                );
            }

            return new RouteDecision(
                    null,
                    "No payment provider is currently available.",
                    appliedRules,
                    false
            );
        }

        /*
         * Supported bank but no primary match.
         * Fallback must be used.
         */

        if (providerB != null
                && providerB.isAvailable()) {

            return new RouteDecision(
                    providerB,
                    "No primary routing rule qualified. Fallback ProviderB engaged.",
                    appliedRules,
                    true
            );
        }

        return new RouteDecision(
                null,
                "Bank is supported but no eligible provider is available.",
                appliedRules,
                false
        );
    }
}