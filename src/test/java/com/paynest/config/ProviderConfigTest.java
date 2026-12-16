package com.paynest.config;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProviderConfigTest {

        @Test
        void providerPriorityCanBeConfigured() {

                RoutingConfig config = new RoutingConfig();
                config.setProviderPriority(
                        List.of("ProviderB", "ProviderA"));

                assertEquals(
                        List.of("ProviderB", "ProviderA"),
                        config.getProviderPriority());
        }

        @Test
        void blankProviderPriorityIsRejected() {

                RoutingConfig config = new RoutingConfig();

                assertThrows(
                        IllegalArgumentException.class,
                        () -> config.setProviderPriority(
                                List.of("ProviderA", " ")));
        }

        @Test
        void thresholdsCanBeConfigured() {

                RoutingConfig config = new RoutingConfig();
                config.setThresholds(
                        Map.of("smallPayment", new BigDecimal("2000.00")));

                assertEquals(
                        new BigDecimal("2000.00"),
                        config.threshold("smallPayment", BigDecimal.ZERO));
        }

        @Test
        void invalidThresholdIsRejected() {

                RoutingConfig config = new RoutingConfig();

                assertThrows(
                        IllegalArgumentException.class,
                        () -> config.setThresholds(
                                Map.of("risk.medium", new BigDecimal("-1.00"))));
        }
}
