
package com.paynest.risk;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class BasicRiskEvaluator implements RiskEvaluator {

    private final RoutingConfig config;
    private final RiskConfig riskConfig;

    private final Map<String, Deque<Instant>> attemptsByBank =
            new HashMap<>();

    public BasicRiskEvaluator() {
        this(new RoutingConfig());
    }

    public BasicRiskEvaluator(RoutingConfig config) {

        if (config == null) {
            throw new IllegalArgumentException(
                    "RoutingConfig is required.");
        }

        this.config = config;

        BigDecimal mediumThreshold = BigDecimal.valueOf(
                config.threshold("risk.medium", 5_000.00));

        BigDecimal highThreshold = BigDecimal.valueOf(
                config.threshold("risk.high", 20_000.00));

        int highFrequency = (int) config.threshold(
                "risk.frequency", 5.0);

        long windowMinutes = (long) config.threshold(
                "risk.window.minutes", 10.0);

        this.riskConfig = new RiskConfig(
                mediumThreshold,
                highThreshold,
                highFrequency,
                Duration.ofMinutes(windowMinutes));
    }

    public BasicRiskEvaluator(
            RoutingConfig config,
            RiskConfig riskConfig) {

        if (config == null || riskConfig == null) {
            throw new IllegalArgumentException(
                    "Routing and risk configuration are required.");
        }

        this.config = config;
        this.riskConfig = riskConfig;
    }

    @Override
    public synchronized RiskLevel evaluate(Transaction transaction) {

        if (transaction == null) {
            throw new IllegalArgumentException(
                    "Transaction is required.");
        }

        BigDecimal amount = transaction.getAmount();

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "A positive transaction amount is required.");
        }

        String bankKey = transaction.getBank()
                .trim()
                .toUpperCase(Locale.ROOT);

        Instant timestamp = transaction.getTimestamp();

        Deque<Instant> attempts = attemptsByBank.computeIfAbsent(
                bankKey,
                key -> new ArrayDeque<>());

        Instant cutoff = timestamp.minus(
                riskConfig.getHistoryWindow());

        // Discard attempts outside the configured history window.
        attempts.removeIf(previous -> previous.isBefore(cutoff));

        // Include the current transaction attempt.
        attempts.addLast(timestamp);

        int frequency = attempts.size();

        int mediumFrequency = (int) config.threshold(
                "risk.mediumFrequency", 3.0);

        int highFrequency = riskConfig.getHighFrequencyThreshold();

        // HIGH: high amount OR high transaction frequency.
        if (amount.compareTo(
                riskConfig.getHighRiskThreshold()) >= 0
                || frequency >= highFrequency) {

            return RiskLevel.HIGH;
        }

        // MEDIUM: medium amount OR medium transaction frequency.
        if (amount.compareTo(
                riskConfig.getMediumRiskThreshold()) >= 0
                || frequency >= mediumFrequency) {

            return RiskLevel.MEDIUM;
        }

        return RiskLevel.LOW;
    }
}
