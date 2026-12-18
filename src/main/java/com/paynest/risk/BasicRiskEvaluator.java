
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

        BigDecimal mediumThreshold = config.   threshold("risk.medium", new BigDecimal("5000.00"));

        BigDecimal highThreshold = config.threshold("risk.high", new BigDecimal("20000.00"));

        int highFrequency = config.integerThreshold("risk.frequency", 5);

        long windowMinutes = config.longThreshold("risk.window.minutes", 10);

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

        // Prune only attempts that are too old for this evaluation. Keep later
        // timestamps in history: they may be valid when a later-dated transaction
        // is evaluated, but must never influence this earlier transaction.
        attempts.removeIf(previous -> previous.isBefore(cutoff));

        // Include the current attempt, then count only activity at or before its
        // timestamp. This makes out-of-order evaluations deterministic without
        // allowing future activity to inflate an earlier transaction's risk.
        attempts.addLast(timestamp);
        int frequency = (int) attempts.stream()
                .filter(previous -> !previous.isAfter(timestamp))
                .count();

        int mediumFrequency = config.integerThreshold("risk.mediumFrequency", 3);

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
