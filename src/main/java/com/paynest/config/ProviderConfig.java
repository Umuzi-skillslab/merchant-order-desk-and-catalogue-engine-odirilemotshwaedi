package com.paynest.config;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public record ProviderConfig(
        String providerId,
        Set<String> supportedBanks) {

    public ProviderConfig {

        if (providerId == null
                || providerId.isBlank()) {

            throw new IllegalArgumentException(
                    "Provider id is required.");
        }

        if (supportedBanks == null) {

            throw new IllegalArgumentException(
                    "Supported banks are required.");
        }

        supportedBanks = supportedBanks.stream()
                .map(bank -> bank.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }
}