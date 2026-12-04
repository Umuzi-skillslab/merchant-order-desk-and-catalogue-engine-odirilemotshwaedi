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
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive.");
        }
        if (bank == null || bank.trim().isEmpty()) {
            throw new IllegalArgumentException("Transaction bank is required.");
        }
        if (timestamp == null) {
            throw new IllegalArgumentException("Transaction timestamp is required.");
        }

        this.amount = amount;
        this.bank = bank.trim();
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
