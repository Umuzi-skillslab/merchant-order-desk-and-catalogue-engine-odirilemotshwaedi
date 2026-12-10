package com.paynest.risk;

import com.paynest.domain.Transaction;

import java.math.BigDecimal;

public class BasicRiskEvaluator implements RiskEvaluator {

    private final RiskConfig riskConfig;
    private final TransactionHistoryProvider historyProvider;

    public BasicRiskEvaluator(
            RiskConfig riskConfig,
            TransactionHistoryProvider historyProvider) {

        this.riskConfig = riskConfig;
        this.historyProvider = historyProvider;
    }

    @Override
    public RiskLevel evaluate(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction is required.");
        }
        if (historyProvider == null) {
            throw new IllegalStateException("Transaction history provider is required.");
        }

        int recentCount =
        historyProvider.recentTransactionCount(
                transaction.getBank(),
                riskConfig.getHistoryWindow());

        if (recentCount >= riskConfig.getHighFrequencyThreshold()) {
            return RiskLevel.HIGH;
        }

        BigDecimal amount = transaction.getAmount();

        if (amount.compareTo(
                riskConfig.getHighRiskThreshold()) >= 0) {

            return RiskLevel.HIGH;
        }

        if (amount.compareTo(
                riskConfig.getMediumRiskThreshold()) >= 0) {

            return RiskLevel.MEDIUM;
        }

        return RiskLevel.LOW;
    }
}