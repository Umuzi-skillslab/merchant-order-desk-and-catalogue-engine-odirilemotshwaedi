
package com.paynest.providers;

import java.util.Set;

/**
 * Simulated small-payment and alternative rail.
 * Supports Capitec, ABSA and FNB.
 * Availability can be changed through setAvailable().
 */
public class ProviderB extends BasePaymentProvider {

    public ProviderB() {
        super(Set.of("CAPITEC", "ABSA", "FNB"));
    }

    @Override
    public String getProviderId() {
        return "ProviderB";
    }
}
