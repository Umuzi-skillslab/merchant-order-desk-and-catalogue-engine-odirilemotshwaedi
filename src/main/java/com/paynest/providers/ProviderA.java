
package com.paynest.providers;

import java.util.Set;

/**
 * Simulated standard-value rail.
 * Supports FNB and Standard Bank.
 * Availability can be changed through setAvailable().
 */
public class ProviderA extends BasePaymentProvider {

    public ProviderA() {
        super(Set.of("FNB", "STANDARD BANK"));
    }

    @Override
    public String getProviderId() {
        return "ProviderA";
    }
}
