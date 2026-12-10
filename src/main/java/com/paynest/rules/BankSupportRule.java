package com.paynest.rules;

import java.util.Locale;
import java.util.Objects;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;


/**
 * Checks whether a transaction's bank is supported by any provider.
 */
public class BankSupportRule extends AbstractRoutingRule {

    private final RoutingConfig routingConfig;

    public BankSupportRule(
            int priority, 
            RoutingConfig routingConfig) {
        super(priority);
        this.routingConfig = Objects.requireNonNull(
                routingConfig,
                "Routing configuration cannot be null");
    }

    @Override
    public boolean matches(Transaction transaction) {
        
        if(transaction == null 
            || transaction.getBank() == null
            || transaction.getBank().isBlank()) {
        return false;
        }

        String bank = transaction.getBank()
            .trim()
            .toUpperCase(Locale.ROOT);

        return routingConfig
            .getProviders()
            .values()
            .stream()
            .filter(Objects::nonNull)
            .anyMatch(provider ->
                    provider.supportedBanks()
                    .stream()
                    .filter(Objects::nonNull)
                    .anyMatch(supportedBank ->
                        supportedBank.trim()
                            .equalsIgnoreCase(bank)
                    )
            );
    }


    @Override
    public RuleType ruleType() {
        return RuleType.BANK_SUPPORT;
    }

    @Override
    public String ruleId() {
        return "BANK_SUPPORT_RULE";
    }
}

