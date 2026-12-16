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

class BankSupportRuleTest {

        private static final Instant TIME = Instant.parse("2026-12-11T10:00:00Z");

        @Test void fnbSupportedByProviderA() { 

                assertTrue(rule(List.of(new ProviderA())).matches(context("FNB", List.of(new ProviderA())))); 
        }
        
        @Test void capitecSupportedByProviderB() {
                
                assertTrue(rule(
                        List.of(
                                new ProviderB())).matches(context("CAPITEC", 
                        List.of(
                                new ProviderB())))); 
        }
        
        @Test void unsupportedBankRejected() {
                
                assertFalse(rule(
                        List.of(
                                new ProviderA(), 
                                new ProviderB())).matches(context("DISCOVERY", 
                        List.of(
                                new ProviderA(), 
                                new ProviderB())))); 
        }

        
        @Test void nullContextRejected() { 
                
                assertFalse(new BankSupportRule(0).matches(null)); 
        }

        private static BankSupportRule rule(List<PaymentProvider> providers) {   

                return new BankSupportRule(0); 
        }
        
        private static RoutingContext context(String bank, List<PaymentProvider> providers) {

                return new RoutingContext(
                        new Transaction(
                                new BigDecimal("500"), bank, TIME), providers,
                                new RoutingConfig());
        }
}
