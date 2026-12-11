
package com.paynest.rules;

import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;
import com.paynest.providers.ProviderA;
import com.paynest.providers.ProviderB;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BankSupportRuleTest {

    private static final Instant TEST_TIMESTAMP =
            Instant.parse("2026-12-11T10:00:00Z");

    @Test
    void nullTransactionReturnsFalse() {

        assertFalse(
                rule(List.of(new ProviderA()))
                        .matches(null));
    }

    @Test
    void nullBankReturnsFalse() {

        assertFalse(
                rule(List.of(new ProviderA()))
                        .matches(transactionWithBank(null)));
    }

    @Test
    void blankBankReturnsFalse() {

        assertFalse(
                rule(List.of(new ProviderA()))
                        .matches(transactionWithBank("   ")));
    }

    @Test
    void fnbReturnsTrueWhenProviderASupportsIt() {

        assertTrue(
                rule(List.of(new ProviderA()))
                        .matches(transactionWithBank("FNB")));
    }

    @Test
    void capitecReturnsTrueWhenProviderBSupportsIt() {

        assertTrue(
                rule(List.of(new ProviderB()))
                        .matches(transactionWithBank("CAPITEC")));
    }

    @Test
    void unsupportedBankReturnsFalse() {

        assertFalse(
                rule(List.of(new ProviderA()))
                        .matches(transactionWithBank("DISCOVERY")));
    }

    @Test
    void lowercaseBankIdentifierReturnsCorrectResult() {

        assertTrue(
                rule(List.of(new ProviderA()))
                        .matches(transactionWithBank("fnb")));
    }

    @Test
    void bankIdentifierWithSurroundingWhitespaceReturnsCorrectResult() {

        assertTrue(
                rule(List.of(new ProviderA()))
                        .matches(transactionWithBank("  FNB  ")));
    }

    private static BankSupportRule rule(
            List<PaymentProvider> providers) {

        return new BankSupportRule(0, providers);
    }

    private static Transaction transactionWithBank(String bank) {

        return new Transaction(
                new BigDecimal("500"),
                "FNB",
                TEST_TIMESTAMP) {

            @Override
            public String getBank() {
                return bank;
            }
        };
    }
}
