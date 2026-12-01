package com.paynest.risk;

public interface TransactionHistoryProvider {

    int countRecentTransactions(String bank);
}
