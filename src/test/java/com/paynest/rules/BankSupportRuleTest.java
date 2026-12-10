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

    @Test
    void nullTransactionReturnsFalse() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        assertFalse(
                rule.matches(null));
    }

    @Test
    void nullBankReturnsFalse() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        assertFalse(
                rule.matches(
                        transactionWithBank(null)));
    }

    @Test
    void blankBankReturnsFalse() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        assertFalse(
                rule.matches(
                        transactionWithBank("   ")));
    }

    @Test
    void fnbReturnsTrueWhenProviderASupportsIt() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        assertTrue(
                rule.matches(
                        transactionWithBank("FNB")));
    }

    @Test
    void capitecReturnsTrueWhenProviderBSupportsIt() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        assertTrue(
                rule.matches(
                        transactionWithBank("CAPITEC")));
    }

    @Test
    void unsupportedBankReturnsFalse() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        assertFalse(
                rule.matches(
                        transactionWithBank("DISCOVERY")));
    }

    @Test
    void lowercaseBankIdentifierReturnsCorrectResult() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        assertTrue(
                rule.matches(
                        transactionWithBank("fnb")));
    }

    @Test
    void bankIdentifierWithSurroundingWhitespaceReturnsCorrectResult() {

        BankSupportRule rule =
                new BankSupportRule(
                        0,
                        routingConfig());

        assertTrue(
                rule.matches(
                        transactionWithBank("  FNB  ")));
    }

    private static Transaction transactionWithBank(
            String bank) {

        return new Transaction(
                new BigDecimal("500"),
                "FNB",
                Instant.now()) {

            @Override
            public String getBank() {
                return bank;
            }
        };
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