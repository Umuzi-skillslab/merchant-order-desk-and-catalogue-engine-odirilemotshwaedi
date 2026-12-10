package com.paynest.routing;

import com.paynest.config.ProviderConfig;
import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;
import com.paynest.rules.RoutingRule;
import com.paynest.rules.RuleType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Policy-driven routing engine.
 *
 * Rules are evaluated in ascending priority order.
 * Provider roles are supplied through RoutingConfig.
 */
public class DefaultRoutingEngine implements RoutingEngine {

        private final RoutingConfig routingConfig;
        private final List<RoutingRule> rules;
        private final List<PaymentProvider> providers;

        public DefaultRoutingEngine(
                RoutingConfig routingConfig,
                List<RoutingRule> rules,
                List<PaymentProvider> providers) {

                this.routingConfig = routingConfig;
                this.rules = new ArrayList<>(rules);
                this.providers = new ArrayList<>(providers);
        }

        @Override
        public RouteDecision route(Transaction transaction) {

                if (transaction == null) {
                throw new IllegalArgumentException(
                        "Transaction is required.");
                }

                List<RoutingRule> sortedRules =
                        new ArrayList<>(rules);

                sortedRules.sort(
                        Comparator.comparingInt(
                                RoutingRule::priority));

                boolean bankSupported = false;
                boolean amountRuleMatched = false;
                boolean fallbackAttempted = false;

                List<String> appliedRules =
                        new ArrayList<>();

                for (RoutingRule rule : sortedRules) {

                        boolean matched;

                        if (rule.ruleType()
                                == RuleType.FALLBACK) {

                                matched =
                                        rule.matches(transaction)
                                                && bankSupported
                                                && !amountRuleMatched;

                        } else {

                                matched =
                                        rule.matches(transaction);
                        }

                        appliedRules.add(
                                rule.getClass()
                                        .getSimpleName()
                                        + "="
                                        + matched);

                        if (matched
                                && rule.ruleType()
                                == RuleType.BANK_SUPPORT) {

                                bankSupported = true;
                        }

                        if (matched
                                && rule.ruleType()
                                == RuleType.PRIMARY_ROUTE) {

                                amountRuleMatched = true;
                        }

                        if (matched
                                && rule.ruleType()
                                == RuleType.FALLBACK) {

                                fallbackAttempted = true;
                        }
                }

                /*
                * Unsupported bank.
                */
                if (!bankSupported) {

                        return new RouteDecision(
                                null,
                                "Bank '" + transaction.getBank()
                                        + "' is not supported by any provider.",
                                appliedRules,
                                List.of(),
                                "not-used",
                                false
                        );
                }

                PaymentProvider primaryProvider =
                        findProvider(
                                routingConfig.getPrimaryProviderId());

                PaymentProvider fallbackProvider =
                        findProvider(
                                routingConfig.getFallbackProviderId());

                String primaryProviderName =
                        primaryProvider != null
                                ? primaryProvider.providerId()
                                : routingConfig.getPrimaryProviderId();

                String fallbackProviderName =
                        fallbackProvider != null
                                ? fallbackProvider.providerId()
                                : routingConfig.getFallbackProviderId();

                List<String> providerChecks =
                        new ArrayList<>();

                /*
                * Primary routing path.
                */
                if (amountRuleMatched) {

                        boolean primaryAvailable =
                                checkAvailability(
                                        primaryProvider,
                                        routingConfig.getPrimaryProviderId(),
                                        providerChecks);
                        boolean primarySupportsBank =
                                checkBankSupport(
                                        primaryProvider,
                                        routingConfig.getPrimaryProviderId(),
                                        transaction.getBank(),
                                        providerChecks);

                        if (primaryAvailable && primarySupportsBank) {

                                return new RouteDecision(
                                        primaryProvider,
                                        "Primary policy matched: amount "
                                                + transaction.getAmount()
                                                + " is at or below the configured threshold; "
                                                + primaryProviderName
                                                + " selected.",
                                        appliedRules,
                                        providerChecks,
                                        "not-used",
                                        false
                                );
                        }

                        boolean fallbackAvailable =
                                checkAvailability(
                                        fallbackProvider,
                                        routingConfig.getFallbackProviderId(),
                                        providerChecks);
                        boolean fallbackSupportsBank =
                                checkBankSupport(
                                        fallbackProvider,
                                        routingConfig.getFallbackProviderId(),
                                        transaction.getBank(),
                                        providerChecks);

                        if (fallbackAvailable && fallbackSupportsBank) {

                                recordFailover(appliedRules);

                                return new RouteDecision(
                                        fallbackProvider,
                                        primaryProviderName
                                                + " unavailable or unsupported for bank "
                                                + transaction.getBank()
                                                + ". Fallback "
                                                + fallbackProviderName
                                                + " engaged.",
                                        appliedRules,
                                        providerChecks,
                                        fallbackProviderName,
                                        true
                                );
                        }

                        return new RouteDecision(
                                null,
                                "No primary provider qualified and no eligible fallback provider was available.",
                                appliedRules,
                                providerChecks,
                                "not-selected",
                                true
                        );
                }

                /*
                * Explicit fallback path.
                */
                if (fallbackAttempted) {

                        boolean fallbackAvailable =
                                checkAvailability(
                                        fallbackProvider,
                                        routingConfig.getFallbackProviderId(),
                                        providerChecks);
                        boolean fallbackSupportsBank =
                                checkBankSupport(
                                        fallbackProvider,
                                        routingConfig.getFallbackProviderId(),
                                        transaction.getBank(),
                                        providerChecks);

                        if (fallbackAvailable && fallbackSupportsBank) {

                                recordFailover(appliedRules);

                                return new RouteDecision(
                                        fallbackProvider,
                                        "No primary amount rule matched and "
                                                + primaryProviderName
                                                + " is not selected. Fallback "
                                                + fallbackProviderName
                                                + " engaged.",
                                        appliedRules,
                                        providerChecks,
                                        fallbackProviderName,
                                        true
                                );
                        }

                        return new RouteDecision(
                                null,
                                "Fallback routing was attempted but no eligible fallback provider was available.",
                                appliedRules,
                                providerChecks,
                                "not-selected",
                                true
                        );
                }

                /*
                * Defensive branch.
                * A supported bank reached routing evaluation but no
                * eligible provider could be selected.
                */
                return new RouteDecision(
                        null,
                        "Bank is supported but no eligible provider is available.",
                        appliedRules,
                        providerChecks,
                        "not-selected",
                        true
                );
        }

        private PaymentProvider findProvider(
                        String providerId) {

                        for (PaymentProvider provider : providers) {

                        if (providerId.equals(
                                provider.providerId())) {

                                return provider;
                        }
                }

                return null;
        }

        private boolean checkAvailability(
                PaymentProvider provider,
                String configuredProviderId,
                List<String> providerChecks) {

                if (provider == null) {
                providerChecks.add(
                        configuredProviderId + ".available=not-configured");
                return false;
                }

                boolean available = provider.isAvailable();
                providerChecks.add(
                        configuredProviderId + ".available=" + available);
                return available;
        }

        private boolean checkBankSupport(
                PaymentProvider provider,
                String configuredProviderId,
                String bank,
                List<String> providerChecks) {

                ProviderConfig providerConfig =
                        routingConfig.providerConfig(
                                provider.providerId());

                boolean supported =
                        providerConfig != null
                        && providerConfig
                                .supportedBanks()
                                .contains(
                                        bank.toUpperCase());

                providerChecks.add(
                        configuredProviderId
                                + ".supportsBank="
                                + supported);

                return supported;
        }

        private void recordFailover(
                        List<String> appliedRules) {

                appliedRules.add(
                        "ProviderFailover=true");
                }
}