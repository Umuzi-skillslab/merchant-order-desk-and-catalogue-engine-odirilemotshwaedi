package com.paynest.routing;

import com.paynest.providers.ProviderB;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DecisionLoggerTest {
    
    @Test
    void logsOneIdentifiableLineForOneDecision() {

        RouteDecision decision = new RouteDecision(
                new ProviderB(),
                "Selected ProviderB for the test decision.",
                List.of("BankSupportRule = true", "FallbackRule = false"),
                false);

        PrintStream original = System.out;

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try {

            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            new DecisionLogger().log(decision);

        } finally {

            System.setOut(original);
        }

        String logged = output.toString(StandardCharsets.UTF_8).strip();
        assertTrue(logged.lines().count() == 1);
        assertTrue(logged.startsWith("[RouteDecision]"));
        assertTrue(logged.contains("provider = ProviderB"));
        assertTrue(logged.contains("fallbackUsed = false"));
    }
}
