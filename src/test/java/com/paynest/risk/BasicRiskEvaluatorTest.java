
package com.paynest.risk;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BasicRiskEvaluatorTest {

        private static final Instant START =
                Instant.parse("2026-12-11T10:00:00Z");

        @Test
        void smallAmountWithLowFrequencyIsLowRisk() {

                assertEquals(
                        RiskLevel.LOW,
                        evaluator().evaluate(
                                transaction("500", "FNB", START)));
        }

        @Test
        void mediumAmountIsMediumRisk() {

                assertEquals(
                        RiskLevel.MEDIUM,
                        evaluator().evaluate(
                                transaction("5000", "FNB", START)));
        }

        @Test
        void highAmountIsHighRisk() {

                assertEquals(
                        RiskLevel.HIGH,
                        evaluator().evaluate(
                                transaction("20000", "FNB", START)));
        }

        @Test
        void thirdRecentAttemptForSameBankIsMediumRisk() {

                BasicRiskEvaluator evaluator = evaluator();

                evaluator.evaluate(transaction("500", "FNB", START));

                evaluator.evaluate(transaction(
                        "500", "FNB", START.plusSeconds(30)));

                assertEquals(
                        RiskLevel.MEDIUM,
                        evaluator.evaluate(transaction(
                                "500", "FNB", START.plusSeconds(60))));
        }

        @Test
        void fifthRecentAttemptForSameBankIsHighRisk() {

                BasicRiskEvaluator evaluator = evaluator();

                for (int i = 0; i < 4; i++) {
                evaluator.evaluate(transaction(
                        "500",
                        "FNB",
                        START.plusSeconds(i * 30L)));
                }

                assertEquals(
                        RiskLevel.HIGH,
                        evaluator.evaluate(transaction(
                                "500",
                                "FNB",
                                START.plusSeconds(120))));
        }

        @Test
        void frequencyIsTrackedSeparatelyForEachBank() {

                BasicRiskEvaluator evaluator = evaluator();

                evaluator.evaluate(transaction("500", "FNB", START));
                evaluator.evaluate(transaction(
                        "500", "FNB", START.plusSeconds(10)));

                assertEquals(
                        RiskLevel.LOW,
                        evaluator.evaluate(transaction(
                                "500", "CAPITEC", START.plusSeconds(20))));
        }

        @Test
        void attemptsOutsideHistoryWindowAreDiscarded() {

                BasicRiskEvaluator evaluator = evaluator();

                evaluator.evaluate(transaction("500", "FNB", START));
                evaluator.evaluate(transaction(
                        "500", "FNB", START.plusSeconds(30)));

                // More than ten minutes after the earlier attempts.
                assertEquals(
                        RiskLevel.LOW,
                        evaluator.evaluate(transaction(
                                "500",
                                "FNB",
                                START.plusSeconds(700))));
        }

        @Test
        void laterAttemptDoesNotIncreaseRiskForEarlierDatedTransaction() {
                BasicRiskEvaluator evaluator = evaluator();

                evaluator.evaluate(transaction("500", "FNB", START.plusSeconds(60)));

                // The previously observed event is in the future relative to this
                // transaction and must not contribute to its historical frequency.
                assertEquals(
                        RiskLevel.LOW,
                        evaluator.evaluate(transaction("500", "FNB", START)));

                // The later event remains available when evaluating a later point
                // in the timeline, proving that the earlier evaluation did not
                // erase valid future history.
                assertEquals(
                        RiskLevel.MEDIUM,
                        evaluator.evaluate(transaction("500", "FNB", START.plusSeconds(120))));
        }

        @Test
        void attemptExactlyAtHistoryWindowBoundaryIsIncludedButOneNanosecondLaterIsExcluded() {
                RoutingConfig config = new RoutingConfig();
                config.setThresholds(Map.of(
                        "risk.medium", new BigDecimal("5000.00"),
                        "risk.high", new BigDecimal("20000.00"),
                        "risk.mediumFrequency", BigDecimal.valueOf(2),
                        "risk.frequency", BigDecimal.valueOf(5),
                        "risk.window.minutes", BigDecimal.TEN));

                BasicRiskEvaluator boundaryEvaluator = new BasicRiskEvaluator(config);
                boundaryEvaluator.evaluate(transaction("500", "FNB", START));
                assertEquals(RiskLevel.MEDIUM, boundaryEvaluator.evaluate(
                        transaction("500", "FNB", START.plusSeconds(600))));

                BasicRiskEvaluator expiredEvaluator = new BasicRiskEvaluator(config);
                expiredEvaluator.evaluate(transaction("500", "FNB", START));
                assertEquals(RiskLevel.LOW, expiredEvaluator.evaluate(
                        transaction("500", "FNB", START.plusSeconds(600).plusNanos(1))));
        }

        @Test
        void rejectsNullTransaction() {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> evaluator().evaluate(null));
        }

        private static BasicRiskEvaluator evaluator() {

                RoutingConfig config = new RoutingConfig();

                config.setThresholds(Map.of(
                        "risk.medium", new BigDecimal("5000.00"),
                        "risk.high", new BigDecimal("20000.00"),
                        "risk.mediumFrequency", BigDecimal.valueOf(3),
                        "risk.frequency", BigDecimal.valueOf(5),
                        "risk.window.minutes", BigDecimal.TEN));

                return new BasicRiskEvaluator(config);
        }

        private static Transaction transaction(
                String amount,
                String bank,
                Instant timestamp) {

                return new Transaction(
                        new BigDecimal(amount),
                        bank,
                        timestamp);
        }
}
