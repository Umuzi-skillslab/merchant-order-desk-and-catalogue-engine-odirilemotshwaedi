package com.paynest.routing;

import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;
import com.paynest.rules.AmountRoutingRule;
import com.paynest.rules.BankSupportRule;
import com.paynest.rules.RoutingRule;
import com.paynest.rules.FallbackRule;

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
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction is required.");
        }

        List<RoutingRule> sortedRules = new ArrayList<>(rules);

        sortedRules.sort(
                Comparator.comparingInt(RoutingRule::priority));

        boolean bankSupported = false;
        boolean amountRuleMatched = false;
        boolean fallbackRuleMatched = false;
        
        List<String> appliedRules = new ArrayList<>();
        
        for (RoutingRule rule : sortedRules) {
        
                boolean matched = false;
        
                if (rule instanceof FallbackRule) {
        
                        matched = rule.matches(transaction)
                                && bankSupported
                                && !amountRuleMatched;
                } else {
        
                        matched = rule.matches(transaction);
                }
        
                appliedRules.add(
                        rule.getClass().getSimpleName()
                                + "="
                                + matched);

        
                if (matched && rule instanceof BankSupportRule) {
                        bankSupported = true;
                }
        
                if (matched && rule instanceof AmountRoutingRule) {
                        amountRuleMatched = true;
                }
        
                if (matched && rule instanceof FallbackRule) {
                        fallbackRuleMatched = true;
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

        PaymentProvider providerA = findProvider("ProviderA");
        PaymentProvider providerB = findProvider("ProviderB");

        /*
        * Primary route
        */
        if (amountRuleMatched) {

                if (providerA != null
                        && providerA.isAvailable()) {

                        return new RouteDecision(
                                providerA,
                                "Primary policy matched: amount "
                                        + transaction.getAmount()
                                        + " is at or below the configured threshold; ProviderA selected.",
                                appliedRules,
                                false
                        );
                }

                if (providerB != null
                        && providerB.isAvailable()) {

                        return new RouteDecision(
                                providerB,
                                "ProviderA unavailable for the supported bank. "
                                        + "Fallback ProviderB engaged.",
                                appliedRules,
                                true
                        );
                }

                /*
                * No provider available.
                */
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
        if (fallbackRuleMatched) {

                if (providerB != null
                        && providerB.isAvailable()) {

                        return new RouteDecision(
                                providerB,
                                "No primary amount rule matched and ProviderA is not selected. "
                                        + "Fallback ProviderB engaged.",
                                appliedRules,
                                true
                        );
                }
        }
        
        /*
         * No provider available.
         */
        return new RouteDecision(
                null,
                "Bank is supported but no eligible provider is available.",
                appliedRules,
                false
        );
    }

    private PaymentProvider findProvider(String providerId) {
        for (PaymentProvider provider : providers) {
            if (providerId.equals(provider.providerId())) {
                return provider;
            }
        }
        return null;
    }
}