package com.paynest.rules;

import com.paynest.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class FallbackRuleTest {

    /**
     * The FallbackRule should always match any transaction.
     */
    @Test
    void fallbackRuleAlwaysMatches() {

        FallbackRule rule =
                new FallbackRule(100);

        Transaction transaction =
                new Transaction(
                        new BigDecimal("10000"),
                        "FNB",
                        Instant.now());

        assertTrue(
                rule.matches(transaction));
    }
}