package com.paynest.routing;

public enum FallbackOutcome {
    NOT_ATTEMPTED,
    SELECTED,
    PROVIDER_NOT_CONFIGURED,
    PROVIDER_UNAVAILABLE,
    BANK_NOT_SUPPORTED
}
