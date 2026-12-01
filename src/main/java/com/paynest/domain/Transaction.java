package com.paynest.domain;

import java.time.Instant;
import java.math.BigDecimal;

/**
 * Represents a payment transaction for routing and risk evaluation (Capstone 3).
 */
public class Transaction {

    private final BigDecimal amount;
    private final String bank;
    private final Instant timestamp;

    public Transaction(BigDecimal amount, String bank, Instant timestamp) {
        this.amount = amount;
        this.bank = bank;
        this.timestamp = timestamp;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getBank() {
        return bank;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
