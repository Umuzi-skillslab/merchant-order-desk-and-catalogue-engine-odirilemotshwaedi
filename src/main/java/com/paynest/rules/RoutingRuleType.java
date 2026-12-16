package com.paynest.rules;

/** Semantic role used by the engine to consume a rule's evaluated result. */
public enum RoutingRuleType {
    GENERAL,
    BANK_SUPPORT,
    AMOUNT,
    FALLBACK
}
