package com.paynest.risk;

import java.math.BigDecimal;

/**
 * Immutable configuration for risk evaluation.
 */
public final class RiskConfig {

    private final BigDecimal mediumRiskThreshold;
    private final BigDecimal highRiskThreshold;
    private final int highFrequencyThreshold;

    public RiskConfig(
            BigDecimal mediumRiskThreshold,
            BigDecimal highRiskThreshold,
            int highFrequencyThreshold) {

        this.mediumRiskThreshold = mediumRiskThreshold;
        this.highRiskThreshold = highRiskThreshold;
        this.highFrequencyThreshold = highFrequencyThreshold;
    }

    public BigDecimal getMediumRiskThreshold() {
        return mediumRiskThreshold;
    }

    public BigDecimal getHighRiskThreshold() {
        return highRiskThreshold;
    }

    public int getHighFrequencyThreshold() {
        return highFrequencyThreshold;
    }
}