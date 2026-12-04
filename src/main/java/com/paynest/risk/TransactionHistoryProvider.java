package com.paynest.risk;

public interface TransactionHistoryProvider {

    int recentTransactionCount(
        String bank,
        java.time.Duration historyWindow);
}
