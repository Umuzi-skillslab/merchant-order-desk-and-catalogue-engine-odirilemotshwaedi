package com.paynest.rules;

import com.paynest.config.RoutingConfig;
import com.paynest.config.ProviderConfig;
import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BankSupportRuleTest {

    /**
     *  Test that transactions from supported banks match the rule.
     */
    @Test
    void matchesSupportedBank() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        Transaction transaction =
                new Transaction(
                        new BigDecimal("500"),
                        "FNB",
                        Instant.now());

        assertTrue(
                rule.matches(transaction));
    }

    /**
     * Test that transactions from unsupported banks do not match the rule.
     */
    @Test
    void rejectsUnsupportedBank() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        Transaction transaction =
                new Transaction(
                        new BigDecimal("500"),
                        "DISCOVERY",
                        Instant.now());

        assertFalse(
                rule.matches(transaction));
    }

    private static RoutingConfig routingConfig() {
        return new RoutingConfig(
                new BigDecimal("1000"),
                "ProviderA",
                "ProviderB",
                Map.of(
                        "ProviderA",
                        new ProviderConfig(
                                "ProviderA",
                                Set.of("FNB")
                        ),
                        "ProviderB",
                        new ProviderConfig(
                                "ProviderB",
                                Set.of("CAPITEC")
                        )
                )
        );
    }
}