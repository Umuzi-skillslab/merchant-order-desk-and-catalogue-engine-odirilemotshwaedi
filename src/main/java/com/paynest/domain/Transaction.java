package com.paynest.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** A bank-scoped payment attempt. Amounts are represented as double in the supplied skeleton. */
public class Transaction {

    private final BigDecimal amount;
    private final String bank;
    private final Instant timestamp;

    public Transaction(BigDecimal amount, String bank, Instant timestamp) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
        
            throw new IllegalArgumentException("Transaction amount must be positive.");
        }

        if (bank == null || bank.isBlank()) {
            
            throw new IllegalArgumentException("Bank is required.");
        }

        this.amount = amount;
        this.bank = bank.trim().toUpperCase(java.util.Locale.ROOT);
        this.timestamp = Objects.requireNonNull(timestamp, "Timestamp is required.");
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
