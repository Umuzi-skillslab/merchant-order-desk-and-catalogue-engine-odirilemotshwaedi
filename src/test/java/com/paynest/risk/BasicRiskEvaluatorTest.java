package com.paynest.risk;

import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;
import java.time.Duration;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class BasicRiskEvaluatorTest {
    
        private static final RiskConfig TEST_CONFIG =
                new RiskConfig(
                        new BigDecimal("1000"),
                        new BigDecimal("5000"),
                        10,
                        Duration.ofHours(24)
                );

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