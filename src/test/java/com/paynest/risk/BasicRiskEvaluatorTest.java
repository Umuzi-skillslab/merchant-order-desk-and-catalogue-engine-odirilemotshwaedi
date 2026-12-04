package com.paynest.risk;

import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;
import java.time.Duration;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the BasicRiskEvaluator class.
 * These tests cover various scenarios to ensure that the risk evaluation logic
 * behaves as expected based on transaction amount and frequency.
 */

class BasicRiskEvaluatorTest {
    
        private static final RiskConfig TEST_CONFIG =
                new RiskConfig(
                        new BigDecimal("1000"),
                        new BigDecimal("5000"),
                        10,
                        Duration.ofHours(24)
                );

        // Test cases for BasicRiskEvaluator

        /**
         * Test that a small transaction is evaluated as low risk.
         */
        @Test
        void returnsLowRiskForSmallTransaction() {

                TransactionHistoryProvider historyProvider =
                        (bank, historyWindow) -> 1;

                BasicRiskEvaluator evaluator =
                        new BasicRiskEvaluator(
                                TEST_CONFIG,
                                historyProvider);

                Transaction transaction = new Transaction(
                        new BigDecimal("500"),
                        "FNB",
                        Instant.now());

                assertEquals(
                        RiskLevel.LOW,
                        evaluator.evaluate(transaction));
        }

        // Test that a medium transaction is evaluated as medium risk.
        @Test
        void returnsMediumRiskForMidValueTransaction() {

                TransactionHistoryProvider historyProvider =
                        (bank, historyWindow) -> 2;

                BasicRiskEvaluator evaluator =
                        new BasicRiskEvaluator(
                                TEST_CONFIG,
                                historyProvider);

                Transaction transaction = new Transaction(
                        new BigDecimal("1500"),
                        "FNB",
                        Instant.now());

                assertEquals(
                        RiskLevel.MEDIUM,
                        evaluator.evaluate(transaction));
        }

        // Test that a large transaction is evaluated as high risk.
        @Test
        void returnsHighRiskForLargeTransaction() {

                TransactionHistoryProvider historyProvider =
                        (bank, historyWindow) -> 1;

                BasicRiskEvaluator evaluator =
                        new BasicRiskEvaluator(
                                TEST_CONFIG,
                                historyProvider);

                Transaction transaction = new Transaction(
                        new BigDecimal("7000"),
                        "FNB",
                        Instant.now());

                assertEquals(
                        RiskLevel.HIGH,
                        evaluator.evaluate(transaction));
        }

        // Test that a high transaction frequency is evaluated as high risk.
        @Test
        void returnsHighRiskForHighTransactionFrequency() {

                TransactionHistoryProvider historyProvider =
                        (bank, historyWindow) -> 12;

                BasicRiskEvaluator evaluator =
                        new BasicRiskEvaluator(
                                TEST_CONFIG,
                                historyProvider);

                Transaction transaction = new Transaction(
                        new BigDecimal("500"),
                        "FNB",
                        Instant.now());

                assertEquals(
                        RiskLevel.HIGH,
                        evaluator.evaluate(transaction));
        }

        // Test that a transaction at the medium threshold is evaluated as medium risk.
        @Test
        void returnsMediumRiskAtMediumThreshold() {

                TransactionHistoryProvider historyProvider =
                        (bank, historyWindow) -> 1;

                BasicRiskEvaluator evaluator =
                        new BasicRiskEvaluator(
                                TEST_CONFIG,
                                historyProvider);

                Transaction transaction = new Transaction(
                        new BigDecimal("1000"),
                        "FNB",
                        Instant.now());

                assertEquals(
                        RiskLevel.MEDIUM,
                        evaluator.evaluate(transaction));
        }

        // Test that a transaction at the high threshold is evaluated as high risk.
        @Test
        void returnsHighRiskAtHighThreshold() {

        TransactionHistoryProvider historyProvider =
                (bank, historyWindow) -> 1;

        BasicRiskEvaluator evaluator =
                new BasicRiskEvaluator(
                        TEST_CONFIG,
                        historyProvider);

        Transaction transaction = new Transaction(
                new BigDecimal("5000"),
                "FNB",
                Instant.now());

        assertEquals(
                RiskLevel.HIGH,
                evaluator.evaluate(transaction));
        }
}