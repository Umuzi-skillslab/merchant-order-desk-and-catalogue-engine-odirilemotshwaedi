package com.paynest.rules;

import com.paynest.config.RoutingConfig;
import com.paynest.domain.Transaction;
import com.paynest.providers.PaymentProvider;
import com.paynest.providers.ProviderA;
import com.paynest.providers.ProviderB;
import com.paynest.routing.RoutingContext;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FallbackRuleTest {

    private static final Instant TIME = Instant.parse("2026-12-11T10:00:00Z");

    @Test void matchesWhenAlternativeIsAvailable() {

        ProviderA providerA = new ProviderA(); 
        providerA.setAvailable(false);

        RoutingContext context = context("FNB", 
                                        List.of(providerA, new ProviderB()), 
                                        "ProviderA");

        assertTrue(new FallbackRule(2).matches(context));
    }

    @Test void missingPreferredProviderCanFallback() {

        RoutingContext context = context("FNB", 
                                        List.of(new ProviderB()), 
                                        "ProviderMissing");

        assertTrue(new FallbackRule(2).matches(context));
    }

    @Test void rejectsUnsupportedBank() {

        RoutingContext context = context("UNKNOWN_BANK", 
                                        List.of(new ProviderA(), 
                                        new ProviderB()),
                                        "ProviderA");

        assertFalse(new FallbackRule(2).matches(context));
    }

    @Test void rejectsWhenNoAlternativeIsAvailable() {

        ProviderA providerA = new ProviderA(); 
        ProviderB providerB = new ProviderB(); 
        
        providerA.setAvailable(false); 
        providerB.setAvailable(false);

        RoutingContext context = context("FNB", 
                                        List.of(providerA, providerB),
                                        "ProviderA");

        assertFalse(new FallbackRule(2).matches(context));
    }

    private static RoutingContext context(String bank, List<PaymentProvider> providers, String preferred) {
        
        RoutingContext context = new RoutingContext(
                                    new Transaction(new BigDecimal("500"), bank, TIME), 
                                    providers, 
                                    new RoutingConfig());

        context.selectPreferredProvider(preferred);
        
        return context;
    }
}
