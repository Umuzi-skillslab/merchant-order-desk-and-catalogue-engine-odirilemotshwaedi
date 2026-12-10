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
import java.util.Locale;
import java.util.Objects;

/**
 * Default implementation of the payment routing engine.
 *
 * Rules are evaluated in ascending priority order. Java's stable list sort
 * preserves their original insertion order when priorities are equal.
 * Provider candidates with equal rule priority are resolved alphabetically
 * by provider ID. Provider failover is recorded separately from rule matches.
 */
public class DefaultRoutingEngine implements RoutingEngine {

        private final RoutingConfig routingConfig;
        private final List<RoutingRule> rules;
        private final List<PaymentProvider> providers;

        public DefaultRoutingEngine(
                RoutingConfig routingConfig,
                List<RoutingRule> rules,
                List<PaymentProvider> providers) {

                this.routingConfig = Objects.requireNonNull(
                        routingConfig,
                        "Routing configuration is required.");
                Objects.requireNonNull(rules, "Routing rules are required.");
                Objects.requireNonNull(providers, "Payment providers are required.");

                if (rules.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException(
                        "Routing rules cannot contain null entries.");
                }
                if (providers.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException(
                        "Payment providers cannot contain null entries.");
                }

                this.rules = new ArrayList<>(rules);
                this.providers = new ArrayList<>(providers);
        }

        @Override
        public RouteDecision route(Transaction transaction) {

                if (transaction == null) {
                throw new IllegalArgumentException("Transaction is required.");
                }

                // List.sort is stable: equal-priority rules retain insertion order.
                List<RoutingRule> sortedRules = new ArrayList<>(rules);
                sortedRules.sort(Comparator.comparingInt(RoutingRule::priority));

                List<String> appliedRules = new ArrayList<>();
                List<String> providerChecks = new ArrayList<>();
                List<RoutingRule> matchingPrimaryRules = new ArrayList<>();
                List<RoutingRule> fallbackRules = new ArrayList<>();
                boolean hasBankSupportRules = false;
                boolean bankSupportMatched = false;

                /*
                * Evaluate all non-fallback rules in priority order. In particular,
                * do not require a BankSupportRule to be present: small/custom rule
                * sets must still execute their PRIMARY_ROUTE rules.
                */
                for (RoutingRule rule : sortedRules) {
                RuleType type = rule.ruleType();

                if (type == RuleType.FALLBACK) {
                        fallbackRules.add(rule);
                        continue;
                }

                boolean matched = rule.matches(transaction);
                appliedRules.add(rule.getClass().getSimpleName() + "=" + matched);

                if (type == RuleType.BANK_SUPPORT) {
                        hasBankSupportRules = true;
                        if (matched) {
                        bankSupportMatched = true;
                        }
                } else if (type == RuleType.PRIMARY_ROUTE && matched
                        && rule.candidateProviderId() != null
                        && !rule.candidateProviderId().isBlank()) {
                        matchingPrimaryRules.add(rule);
                }
                }

                // If bank support rules were supplied, at least one must match.
                // If none were supplied, custom rule sets can still be evaluated.
                boolean bankSupported = !hasBankSupportRules || bankSupportMatched;

                // Evaluate fallback rules as part of the audit trail even when the
                // primary route succeeds. They match only when no primary rule did.
                boolean fallbackRuleMatched = false;
                for (RoutingRule rule : fallbackRules) {
                boolean ruleMatches = rule.matches(transaction);
                boolean effectiveMatch = bankSupported
                        && matchingPrimaryRules.isEmpty()
                        && ruleMatches;

                appliedRules.add(
                        rule.getClass().getSimpleName() + "=" + effectiveMatch);

                if (effectiveMatch) {
                        fallbackRuleMatched = true;
                }
                }

                // An explicitly unsupported bank is not eligible for fallback.
                if (!bankSupported) {
                return new RouteDecision(
                        null,
                        "Bank '" + transaction.getBank()
                                + "' is not supported by any provider.",
                        appliedRules,
                        providerChecks,
                        "not-attempted",
                        false,
                        FallbackOutcome.NOT_ATTEMPTED,
                        false);
                }

                for (RoutingRule rule : matchingPrimaryRules) {
                String providerId = rule.candidateProviderId();
                PaymentProvider provider = findProvider(providerId);

                boolean available = checkAvailability(
                        provider, providerId, providerChecks);
                boolean supportsBank = checkBankSupport(
                        provider, providerId, transaction.getBank(), providerChecks);

                if (available && supportsBank) {
                        return new RouteDecision(
                                provider,
                                "Selected " + providerId
                                        + " using rule " + rule.ruleId()
                                        + " at priority " + rule.priority() + ".",
                                appliedRules,
                                providerChecks,
                                "not-attempted",
                                false,
                                FallbackOutcome.NOT_ATTEMPTED,
                                false);
                }
                }

                // A matched primary route whose provider failed eligibility triggers
                // operational failover; it does not turn FallbackRule into a match.
                if (!matchingPrimaryRules.isEmpty()) {
                return attemptFallback(
                        transaction,
                        appliedRules,
                        providerChecks,
                        "Primary providers were unavailable or unsupported for bank "
                                + transaction.getBank() + ".");
                }

                if (fallbackRuleMatched) {
                return attemptFallback(
                        transaction,
                        appliedRules,
                        providerChecks,
                        "No primary routing rule matched.");
                }

                return new RouteDecision(
                        null,
                        "Bank is supported but no eligible routing rule or provider is available.",
                        appliedRules,
                        providerChecks,
                        "not-attempted",
                        false,
                        FallbackOutcome.NOT_ATTEMPTED,
                        false);
        }

        private RouteDecision attemptFallback(
                Transaction transaction,
                List<String> appliedRules,
                List<String> providerChecks,
                String reason) {

                String fallbackProviderId = routingConfig.getFallbackProviderId();
                PaymentProvider fallbackProvider = findProvider(fallbackProviderId);

                boolean available = checkAvailability(
                        fallbackProvider, fallbackProviderId, providerChecks);
                boolean supportsBank = checkBankSupport(
                        fallbackProvider,
                        fallbackProviderId,
                        transaction.getBank(),
                        providerChecks);

                FallbackOutcome outcome;
                if (fallbackProvider == null) {
                outcome = FallbackOutcome.PROVIDER_NOT_CONFIGURED;
                } else if (!available) {
                outcome = FallbackOutcome.PROVIDER_UNAVAILABLE;
                } else if (!supportsBank) {
                outcome = FallbackOutcome.BANK_NOT_SUPPORTED;
                } else {
                outcome = FallbackOutcome.SELECTED;
                }

                boolean fallbackUsed = outcome == FallbackOutcome.SELECTED;
                String description = outcome.name()
                        .toLowerCase(Locale.ROOT)
                        .replace('_', ' ');
                String fallbackAction = fallbackUsed
                        ? "attempted; selected " + fallbackProviderId
                        : "attempted; " + description.replace(' ', '-');
                String decisionReason = fallbackUsed
                        ? reason + " Fallback provider " + fallbackProviderId + " selected."
                        : reason + " Fallback attempt failed: " + description + ".";

                return new RouteDecision(
                        fallbackUsed ? fallbackProvider : null,
                        decisionReason,
                        appliedRules,
                        providerChecks,
                        fallbackAction,
                        true,
                        outcome,
                        fallbackUsed);
        }

        private PaymentProvider findProvider(String providerId) {
                if (providerId == null || providerId.isBlank()) {
                return null;
                }
                for (PaymentProvider provider : providers) {
                if (providerId.equals(provider.providerId())) {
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
                providerChecks.add(configuredProviderId + ".available=not-configured");
                return false;
                }
                boolean available = provider.isAvailable();
                providerChecks.add(configuredProviderId + ".available=" + available);
                return available;
        }

        private boolean checkBankSupport(
                PaymentProvider provider,
                String configuredProviderId,
                String bank,
                List<String> providerChecks) {

                if (provider == null) {
                providerChecks.add(configuredProviderId
                        + ".supportsBank=false (provider-not-configured)");
                return false;
                }
                if (bank == null || bank.isBlank()) {
                providerChecks.add(configuredProviderId
                        + ".supportsBank=false (invalid-bank)");
                return false;
                }

                ProviderConfig providerConfig =
                        routingConfig.providerConfig(configuredProviderId);
                boolean supported = providerConfig != null
                        && providerConfig.supportedBanks() != null
                        && providerConfig.supportedBanks().stream()
                                .filter(Objects::nonNull)
                                .anyMatch(configuredBank ->
                                        configuredBank.trim().equalsIgnoreCase(bank.trim()));

                providerChecks.add(
                        configuredProviderId + ".supportsBank=" + supported);
                return supported;
        }
}
