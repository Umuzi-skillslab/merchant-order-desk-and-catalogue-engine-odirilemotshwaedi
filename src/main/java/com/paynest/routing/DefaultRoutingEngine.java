package com.paynest.routing;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;
import com.paynest.rules.RoutingRule;
import com.paynest.rules.RoutingRuleType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Policy-driven router. Lower rule priority numbers execute first. */
public class DefaultRoutingEngine implements RoutingEngine {

        private final List<RoutingRule> rules;
        private final List<PaymentProvider> providers;
        private final RoutingConfig config;

        public DefaultRoutingEngine(
                List<RoutingRule> rules, List<PaymentProvider> providers) {

                this(rules, providers, new RoutingConfig());
        }

        public DefaultRoutingEngine(
                List<RoutingRule> rules, List<PaymentProvider> providers,
                RoutingConfig config) {

                if (
                rules == null 
                || providers == null 
                || config == null
                || rules.stream()
                        .anyMatch(Objects::isNull)
                || providers.stream()
                        .anyMatch(Objects::isNull)) {

                throw new IllegalArgumentException("Rules, providers and config are required and cannot contain null entries.");
                }

                this.rules = List.copyOf(rules);
                this.providers = List.copyOf(providers);
                this.config = config;
                validateRuleDependencies(this.rules);
        }

        @Override
        public RouteDecision route(Transaction transaction) {
                
                if (transaction == null) {

                throw new IllegalArgumentException("Transaction is required.");
                }

                if (transaction.getAmount() == null || transaction.getAmount().signum() <= 0) {

                throw new IllegalArgumentException("Transaction amount must be positive.");
                }

                List<PaymentProvider> deterministicProviders = orderProviders();

                RoutingContext context = new RoutingContext(transaction, deterministicProviders, config);

                BigDecimal configuredSmallPaymentThreshold = config.threshold(
                        "smallPayment", new BigDecimal("1000.00"));

                boolean configuredSmallPayment = transaction.getAmount()
                        .compareTo(configuredSmallPaymentThreshold) <= 0;

                // Seed the context so a fallback rule remains meaningful even if no amount rule is configured.
                context.selectPreferredProvider(configuredSmallPayment
                        ? config.getSmallPaymentProviderId()
                        : config.getProviderPriority().get(0));

                List<RoutingRule> orderedRules = new ArrayList<>(rules);

                // List.sort is stable, preserving insertion order for equal priorities.
                orderedRules.sort(Comparator.comparingInt(RoutingRule::priority));

                List<String> audit = new ArrayList<>();
                String decisionId = UUID.randomUUID().toString();

                audit.add("decision.id = " + decisionId);
                audit.add("transaction.timestamp = " + transaction.getTimestamp());
                audit.add("transaction.amount = " + transaction.getAmount().toPlainString());
                audit.add("transaction.bank = " + transaction.getBank());

                Map<RoutingRuleType, Boolean> ruleResults = new LinkedHashMap<>();
                boolean amountDecisionSet = false;
                boolean smallPaymentDecision = false;

                for (RoutingRule rule : orderedRules) {

                // Every configured rule is evaluated through its own predicate.
                boolean matched = rule.matches(context);

                        audit.add(rule.ruleName() + " = " + matched + " (priority = " + rule.priority() + ")");

                        ruleResults.merge(rule.ruleType(), matched, (previous, current) -> previous || current);

                        if (rule.ruleType() == RoutingRuleType.BANK_SUPPORT) {

                                context.recordBankSupportDecision(ruleResults.get(RoutingRuleType.BANK_SUPPORT));
                        }

                        if (rule.ruleType() == RoutingRuleType.AMOUNT && !amountDecisionSet) {

                                smallPaymentDecision = matched;
                                String preferredId = matched
                                        ? config.getSmallPaymentProviderId()
                                        : config.getProviderPriority().get(0);

                                context.selectPreferredProvider(preferredId);
                                amountDecisionSet = true;
                        }
                }

                // If no amount rule was supplied, use the configured monetary threshold as policy default.
                if (!amountDecisionSet) {

                        BigDecimal threshold = config.threshold(
                                "smallPayment", new BigDecimal("1000.00"));

                        smallPaymentDecision = transaction.getAmount().compareTo(threshold) <= 0;

                        context.selectPreferredProvider(smallPaymentDecision
                                ? config.getSmallPaymentProviderId()
                                : config.getProviderPriority().get(0));

                }

                // The engine never re-evaluates bank support. Only the configured rule may approve it.
                if (!ruleResults.containsKey(RoutingRuleType.BANK_SUPPORT)) {

                        audit.add("fallback.attempted = false");
                        audit.add("fallback.succeeded = false");

                        return new RouteDecision(null,
                                "No BankSupportRule was configured; bank support cannot be established.",
                                audit, false, decisionId, transaction.getTimestamp());

                }

                boolean bankSupported = ruleResults.get(RoutingRuleType.BANK_SUPPORT);

                if (!bankSupported) {

                        audit.add("fallback.attempted = false");
                        audit.add("fallback.succeeded = false");

                        return new RouteDecision(null,
                                "BankSupportRule did not approve bank '" + transaction.getBank()
                                        + "'; no provider was selected.",
                                audit, false, decisionId, transaction.getTimestamp());
                }

                PaymentProvider preferred = context.preferredProvider();
                String preferredId = context.preferredProviderId();
                audit.add("preferredProvider = " + preferredId);
                audit.add("preferredProvider.registered = " + (preferred != null));

                List<PaymentProvider> eligibleAlternatives = new ArrayList<>();

                for (PaymentProvider provider : deterministicProviders) {

                        boolean supported = provider.supportsBank(transaction.getBank());

                        boolean available = provider.isAvailable();

                        audit.add(provider.getProviderId() + ".supportsBank = " + supported);
                        audit.add(provider.getProviderId() + ".available = " + available);

                        if (provider != preferred && supported && available) {

                                eligibleAlternatives.add(provider);
                        }
                }

                if (context.isEligible(preferred)) {

                        audit.add("fallback.attempted = false");
                        audit.add("fallback.succeeded = false");

                        return new RouteDecision(preferred,
                                "Selected " + preferred.getProviderId() + " as the configured preferred "
                                        + (smallPaymentDecision ? "small-payment" : "standard-payment") + " provider.",
                                audit, false, decisionId, transaction.getTimestamp());
                }

                // Use the FallbackRule's actual evaluated result; do not recalculate its predicate here.
                boolean fallbackMatched = ruleResults.getOrDefault(RoutingRuleType.FALLBACK, false);

                audit.add("fallback.attempted = true");

                if (!fallbackMatched || eligibleAlternatives.isEmpty()) {

                        audit.add("fallback.succeeded = false");

                        String cause = preferred == null
                                ? "configured preferred provider '" + preferredId + "' is not registered"
                                : "preferred provider '" + preferredId + "' is unavailable or does not support the bank";

                        return new RouteDecision(null,
                                "Fallback could not select a provider because " + cause
                                + " and no eligible alternative was approved by FallbackRule.",
                                audit, false, decisionId, transaction.getTimestamp());
                }

                // eligibleAlternatives inherits configured provider priority; ties therefore
                // resolve to the first eligible provider in that deterministic order.
                PaymentProvider fallback = eligibleAlternatives.get(0);

                audit.add("fallback.provider = " + fallback.getProviderId());
                audit.add("fallback.succeeded = true");

                String cause = preferred == null
                        ? "configured preferred provider '" + preferredId + "' is not registered"
                        : "preferred provider '" + preferredId + "' is not eligible";

                return new RouteDecision(fallback,
                        "Fallback engaged because " + cause + "; selected eligible alternative '"
                        + fallback.getProviderId() + "'.",
                        audit, true, decisionId, transaction.getTimestamp());
                }

        /**
         * FallbackRule consumes two decisions: the preferred provider selected by
         * AMOUNT policy and the result recorded by BANK_SUPPORT. Both dependencies
         * must execute at a strictly earlier priority than FALLBACK. Equal priorities
         * are rejected because insertion order must not silently define dependencies.
         */
        private static void validateRuleDependencies(List<RoutingRule> rules) {
                List<RoutingRule> fallbackRules = rules.stream()
                        .filter(rule -> rule.ruleType() == RoutingRuleType.FALLBACK)
                        .toList();
                if (fallbackRules.isEmpty()) {
                return;
                }

                List<RoutingRule> amountRules = rules.stream()
                        .filter(rule -> rule.ruleType() == RoutingRuleType.AMOUNT)
                        .toList();
                List<RoutingRule> bankRules = rules.stream()
                        .filter(rule -> rule.ruleType() == RoutingRuleType.BANK_SUPPORT)
                        .toList();

                if (amountRules.isEmpty() || bankRules.isEmpty()) {
                throw new IllegalArgumentException(
                        "FallbackRule requires both AMOUNT and BANK_SUPPORT rules.");
                }

                int firstFallbackPriority = fallbackRules.stream()
                        .mapToInt(RoutingRule::priority).min().orElseThrow();
                int latestDependencyPriority = java.util.stream.Stream
                        .concat(amountRules.stream(), bankRules.stream())
                        .mapToInt(RoutingRule::priority).max().orElseThrow();

                if (latestDependencyPriority >= firstFallbackPriority) {
                throw new IllegalArgumentException(
                        "Invalid routing rule order: every AMOUNT and BANK_SUPPORT rule "
                        + "must have a strictly lower priority number than every FALLBACK rule.");
                }
        }

        /** Provider priority is explicit; unlisted registered providers are a deterministic final tier. */
        private List<PaymentProvider> orderProviders() {

                        List<PaymentProvider> ordered = new ArrayList<>();

                        Set<String> added = new HashSet<>();

                        for (String id : config.getProviderPriority()) {

                                addProvider(id, ordered, added);
                        }

                        addProvider(config.getSmallPaymentProviderId(), ordered, added);

                        providers.stream()
                                .filter(provider -> !added.contains(normalize(provider.getProviderId())))
                                .sorted(Comparator.comparing(PaymentProvider::getProviderId,
                                        String.CASE_INSENSITIVE_ORDER))
                                .forEach(provider -> {
                                ordered.add(provider);
                                added.add(normalize(provider.getProviderId()));
                                });

                        return List.copyOf(ordered);
                }

                private void addProvider(String id, List<PaymentProvider> ordered, Set<String> added) {

                        String normalized = normalize(id);

                        if (normalized.isEmpty() || !added.add(normalized)) {

                                return;
                        }

                        providers.stream()
                                .filter(provider -> normalize(provider.getProviderId()).equals(normalized))
                                .findFirst().ifPresent(ordered::add);

                        if (ordered.stream().noneMatch(provider -> normalize(provider.getProviderId()).equals(normalized))) {

                                added.remove(normalized);
                        }
                }

                private static String normalize(String value) {
                        
                        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
                }
}
