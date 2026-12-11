
package com.paynest.routing;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;
import com.paynest.rules.AmountRoutingRule;
import com.paynest.rules.BankSupportRule;
import com.paynest.rules.FallbackRule;
import com.paynest.rules.RoutingRule;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class DefaultRoutingEngine implements RoutingEngine {

        private final List<RoutingRule> rules;
        private final List<PaymentProvider> providers;
        private final RoutingConfig config;

        public DefaultRoutingEngine(
                List<RoutingRule> rules,
                List<PaymentProvider> providers) {

                this(rules, providers, new RoutingConfig());
        }

        public DefaultRoutingEngine(
                List<RoutingRule> rules,
                List<PaymentProvider> providers,
                RoutingConfig config) {

                if (rules == null || providers == null || config == null) {
                throw new IllegalArgumentException(
                        "Rules, providers and config are required.");
                }

                if (rules.stream().anyMatch(java.util.Objects::isNull)
                        || providers.stream().anyMatch(java.util.Objects::isNull)) {

                throw new IllegalArgumentException(
                        "Rules and providers cannot contain null entries.");
                }

                this.rules = new ArrayList<>(rules);
                this.providers = new ArrayList<>(providers);
                this.config = config;
        }

        @Override
        public RouteDecision route(Transaction transaction) {

                if (transaction == null) {
                        throw new IllegalArgumentException(
                        "Transaction is required.");
                }

                if (transaction.getAmount() == null
                        || transaction.getAmount().signum() <= 0) {

                        throw new IllegalArgumentException(
                        "Transaction amount must be positive.");
                }

                List<String> audit = new ArrayList<>();

                // Lower priority numbers execute first.
                // Java's stable sort preserves insertion order for ties.
                List<RoutingRule> orderedRules = new ArrayList<>(rules);

                orderedRules.sort(
                        Comparator.comparingInt(RoutingRule::priority));

                boolean smallPayment = transaction.getAmount().compareTo(
                        BigDecimal.valueOf(
                                config.threshold("smallPayment", 1_000.00))) <= 0;

                List<PaymentProvider> orderedProviders =
                        orderProviders(smallPayment);

                boolean bankSupported = false;
                boolean fallbackRuleMatched = false;
                boolean amountRulePresent = false;
                boolean bankRulePresent = false;
                boolean fallbackRulePresent = false;

                // Evaluate rules without modifying their internal provider lists.
                for (RoutingRule rule : orderedRules) {

                boolean matched;

                if (rule instanceof BankSupportRule) {

                        bankRulePresent = true;

                        matched = orderedProviders.stream()
                                .anyMatch(provider ->
                                        provider.supportsBank(transaction.getBank()));

                        bankSupported = matched;

                } else if (rule instanceof FallbackRule) {

                        fallbackRulePresent = true;

                        matched = fallbackEligible(
                                orderedProviders,
                                transaction);

                        fallbackRuleMatched = matched;

                } else {

                        matched = rule.matches(transaction);

                        if (rule instanceof AmountRoutingRule) {
                        amountRulePresent = true;
                        smallPayment = matched;
                        }
                }

                audit.add(
                        rule.ruleName()
                                + " = " + matched
                                + " (priority = " + rule.priority() + ")");
                }

                // Defensive check when no BankSupportRule is configured.
                if (!bankRulePresent) {

                bankSupported = orderedProviders.stream()
                        .anyMatch(provider ->
                                provider.supportsBank(transaction.getBank()));
                }

                // Unsupported banks never trigger fallback.
                if (!bankSupported) {

                return new RouteDecision(
                        null,
                        "Bank '" + transaction.getBank()
                                + "' is not supported by any configured provider.",
                        audit,
                        false);
                }

                if (orderedProviders.isEmpty()) {

                return new RouteDecision(
                        null,
                        "No registered payment providers are available.",
                        audit,
                        false);
                }

                // Use configured threshold when no amount rule is supplied.
                if (!amountRulePresent) {

                smallPayment = transaction.getAmount().compareTo(
                        BigDecimal.valueOf(
                                config.threshold("smallPayment", 1_000.00))) <= 0;
                }

                String preferredProviderId = smallPayment
                        ? config.getSmallPaymentProviderId()
                        : config.getProviderPriority().get(0);

                PaymentProvider preferredProvider = findProvider(
                        orderedProviders,
                        preferredProviderId);

                if (preferredProvider == null) {

                audit.add(
                        "Preferred provider registered = false ("
                                + preferredProviderId + ")");

                return new RouteDecision(
                        null,
                        "Configured preferred provider '"
                                + preferredProviderId
                                + "' is not registered.",
                        audit,
                        false);
                }

                audit.add(
                        "Preferred provider = "
                                + preferredProvider.getProviderId());

                // Capture each provider's eligibility once for this decision.
                List<PaymentProvider> eligibleProviders = new ArrayList<>();

                boolean primarySupported =
                        preferredProvider.supportsBank(transaction.getBank());

                boolean primaryAvailable =
                        preferredProvider.isAvailable();

                for (PaymentProvider provider : orderedProviders) {

                boolean supported =
                        provider.supportsBank(transaction.getBank());

                boolean available = provider.isAvailable();

                audit.add(
                        provider.getProviderId()
                                + ".supportsBank = " + supported);

                audit.add(
                        provider.getProviderId()
                                + ".available = " + available);

                if (supported && available) {
                        eligibleProviders.add(provider);
                }
                }

                // Preferred provider can process the transaction.
                if (primarySupported && primaryAvailable) {

                audit.add("Fallback attempted = false");
                audit.add("Fallback succeeded = false");

                return new RouteDecision(
                        preferredProvider,
                        "Selected " + preferredProvider.getProviderId()
                                + " as the preferred "
                                + (smallPayment
                                        ? "small-payment"
                                        : "standard-payment")
                                + " provider.",
                        audit,
                        false);
                }

                // A supported bank with an ineligible primary triggers fallback.
                audit.add("Fallback attempted = true");

                if (!fallbackRulePresent) {

                audit.add("Fallback succeeded = false");

                return new RouteDecision(
                        null,
                        "Preferred provider cannot process the transaction "
                                + "and no FallbackRule is configured.",
                        audit,
                        false);
                }

                if (!fallbackRuleMatched || eligibleProviders.isEmpty()) {

                audit.add("Fallback succeeded = false");

                return new RouteDecision(
                        null,
                        "Fallback was attempted, but no eligible alternative "
                                + "provider was available.",
                        audit,
                        false);
                }

                PaymentProvider fallbackProvider = eligibleProviders.stream()
                        .filter(provider -> provider != preferredProvider)
                        .findFirst()
                        .orElse(null);

                if (fallbackProvider == null) {

                audit.add("Fallback succeeded = false");

                return new RouteDecision(
                        null,
                        "Fallback was attempted, but no alternative provider "
                                + "could be selected.",
                        audit,
                        false);
                }

                audit.add(
                        "Fallback provider selected = "
                                + fallbackProvider.getProviderId());

                audit.add("Fallback succeeded = true");

                return new RouteDecision(
                        fallbackProvider,
                        "Selected " + fallbackProvider.getProviderId()
                                + " as fallback because preferred provider "
                                + preferredProvider.getProviderId()
                                + " was "
                                + (!primarySupported
                                        ? "not configured for this bank."
                                        : "unavailable."),
                        audit,
                        true);
        }

        private boolean fallbackEligible(
                List<PaymentProvider> orderedProviders,
                Transaction transaction) {

                if (orderedProviders.size() < 2) {
                return false;
                }

                PaymentProvider preferred = orderedProviders.get(0);

                boolean primaryCanRoute =
                        preferred.supportsBank(transaction.getBank())
                                && preferred.isAvailable();

                if (primaryCanRoute) {
                return false;
                }

                return orderedProviders.stream()
                        .skip(1)
                        .anyMatch(provider ->
                                provider.supportsBank(transaction.getBank())
                                        && provider.isAvailable());
        }

        private PaymentProvider findProvider(
                List<PaymentProvider> orderedProviders,
                String providerId) {

                if (providerId == null || providerId.isBlank()) {
                return null;
                }

                return orderedProviders.stream()
                        .filter(provider ->
                                provider.getProviderId()
                                        .equalsIgnoreCase(providerId))
                        .findFirst()
                        .orElse(null);
        }

        private List<PaymentProvider> orderProviders(
                boolean smallPayment) {

                List<PaymentProvider> ordered = new ArrayList<>();
                Set<String> addedIds = new HashSet<>();

                if (smallPayment) {

                addProvider(
                        config.getSmallPaymentProviderId(),
                        ordered,
                        addedIds);
                }

                for (String providerId : config.getProviderPriority()) {

                addProvider(
                        providerId,
                        ordered,
                        addedIds);
                }

                providers.stream()
                        .filter(provider ->
                                !addedIds.contains(
                                        provider.getProviderId()
                                                .toLowerCase(Locale.ROOT)))
                        .sorted(Comparator.comparing(
                                PaymentProvider::getProviderId,
                                String.CASE_INSENSITIVE_ORDER))
                        .forEach(provider -> {

                        String id = provider.getProviderId()
                                .toLowerCase(Locale.ROOT);

                        if (addedIds.add(id)) {
                                ordered.add(provider);
                        }
                        });

                return ordered;
        }

        private void addProvider(
                String providerId,
                List<PaymentProvider> ordered,
                Set<String> addedIds) {

                if (providerId == null || providerId.isBlank()) {
                return;
                }

                providers.stream()
                        .filter(provider ->
                                provider.getProviderId()
                                        .equalsIgnoreCase(providerId))
                        .findFirst()
                        .ifPresent(provider -> {

                        String id = provider.getProviderId()
                                .toLowerCase(Locale.ROOT);

                        if (addedIds.add(id)) {
                                ordered.add(provider);
                        }
                        });
        }
}
