package com.paynest.risk;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Immutable configuration for risk evaluation.
 */
public final class RiskConfig {

    private final BigDecimal mediumRiskThreshold;
    private final BigDecimal highRiskThreshold;
    private final int highFrequencyThreshold;
    private final Duration historyWindow;

    public RiskConfig(
            BigDecimal mediumRiskThreshold,
            BigDecimal highRiskThreshold,
            int highFrequencyThreshold,
            Duration historyWindow) {

        if (mediumRiskThreshold == null
                || highRiskThreshold == null
                || mediumRiskThreshold.compareTo(BigDecimal.ZERO) < 0
                || highRiskThreshold.compareTo(mediumRiskThreshold) < 0) {

            throw new IllegalArgumentException(
                    "Risk thresholds must be ordered and non-negative.");
        }
        if (highFrequencyThreshold < 1) {

            throw new IllegalArgumentException(
                    "High-frequency threshold must be positive.");
        }

        if (historyWindow == null 
            || historyWindow.isNegative() 
            || historyWindow.isZero()) {

            throw new IllegalArgumentException(
                    "History window must be positive.");
        }

        this.mediumRiskThreshold = mediumRiskThreshold;
        this.highRiskThreshold = highRiskThreshold;
        this.highFrequencyThreshold = highFrequencyThreshold;
        this.historyWindow = historyWindow;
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

    public Duration getHistoryWindow() {
        
        return historyWindow;
    }
}