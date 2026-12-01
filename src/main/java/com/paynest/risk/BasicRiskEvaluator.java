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

        int frequency =
                historyProvider.countRecentTransactions(
                        transaction.getBank());

        if (frequency >= riskConfig.getHighFrequencyThreshold()) {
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