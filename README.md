# PayNest

PayNest is a lightweight Java commerce and payment simulation designed for small businesses in South Africa. It demonstrates product catalogue management, order creation, receipt generation, payment processing simulations, intelligent payment-provider routing, and transaction risk evaluation.

The project uses **Java 21** and **Maven**. Its object-oriented architecture separates domain models, services, payment methods, routing rules, payment providers, and risk evaluation.

> [!IMPORTANT]
> PayNest is an educational simulation. It does not connect to real banks or payment providers, process real financial transactions, or transfer money.

## Features

### Product catalogue

- Add and manage products.
- Retrieve products using their IDs or exact names.
- Maintain product information and prices.

### Order management

- Create customer orders.
- Validate order items and positive quantities.
- Calculate order totals.
- Use `BigDecimal` for monetary calculations to avoid floating-point precision problems.

### Payment simulation

- Supports simulated payment methods:
  - Card
  - EFT
  - PayPal
  - Digital Wallet
- Validates payment amounts.
- Generates payment results and receipts.
- Formats monetary values using the South African Rand (ZAR).

### Intelligent payment routing

- Simulates two upstream payment providers: ProviderA and ProviderB.
- Evaluates routing rules according to priority.
- Supports configurable provider priority and payment thresholds.
- Checks provider availability and bank support.
- Selects an eligible alternative provider when the preferred provider cannot process a transaction.
- Prevents unsupported banks from being routed to an ineligible provider.
- Records routing evaluations and provider-selection decisions.

### Transaction risk evaluation

- Assigns a first-pass risk level to transactions.
- Supports LOW, MEDIUM, and HIGH risk classifications.
- Uses configurable risk thresholds.
- Evaluates transaction amount and recent transaction frequency.
- Counts only attempts inside the configured history window whose timestamps are at or before the transaction being evaluated. Out-of-order evaluations therefore cannot score an earlier transaction using future activity; later events remain available for subsequent later-dated evaluations.

### Routing audit identifiers

Each routing decision receives a unique decision identifier. Its audit record includes both that identifier and the transaction's event timestamp, alongside rule results, provider checks and fallback outcomes. The decision logger prints the identifier and transaction timestamp so similar attempts can be distinguished during review and replay.

## Technologies

| Technology | Purpose |
|---|---|
| Java 21 | Application development |
| Maven | Build and dependency management |
| JUnit 5 | Automated testing |
| BigDecimal | Accurate monetary calculations |
| Git | Version control |

## Getting started

### Prerequisites

- Java Development Kit (JDK) 21 or later.
- Apache Maven.
- Git.

### Clone the repository

```bash
git clone https://github.com/Umuzi-skillslab/merchant-order-desk-and-catalogue-engine-odirilemotshwaedi.git
```

Navigate into the project:

```bash
cd merchant-order-desk-and-catalogue-engine-odirilemotshwaedi
```

### Compile the project

```bash
mvn compile
```

### Run the application

```bash
mvn exec:java
```

### Run the tests

Run the complete automated test suite:

```bash
mvn clean test
```

Compile the test classes without executing them:

```bash
mvn test-compile
```

## Project structure

The project follows a package-based structure to separate responsibilities.

```text
src/
├── main/
│   └── java/
│       └── com/
│           └── paynest/
│               ├── app/
│               ├── config/
│               ├── domain/
│               ├── helperMethod/
│               ├── payment/
│               ├── providers/
│               ├── risk/
│               ├── routing/
│               ├── rules/
│               └── service/
│
└── test/
    └── java/
        └── com/
            └── paynest/
                ├── config/
                ├── payment/
                ├── providers/
                ├── risk/
                ├── routing/
                ├── rules/
                └── service/
```

### Package responsibilities

| Package | Responsibility |
|---|---|
| `app` | Application entry point and execution |
| `config` | Routing and risk configuration |
| `domain` | Core business objects and transaction models |
| `helperMethod` | Supporting utility methods |
| `payment` | Payment method implementations |
| `providers` | Simulated payment-provider implementations |
| `risk` | Transaction risk evaluation |
| `routing` | Routing engine and routing decisions |
| `rules` | Individual routing rules |
| `service` | Business operations and application services |

## Application example

The main application demonstrates the commerce workflow by creating a product catalogue, creating a customer order, calculating the total, generating a receipt, and simulating checkout.

Example customer and order:

| Product | Quantity | Unit price | Subtotal |
|---|---:|---:|---:|
| Laptop | 1 | R12,000.00 | R12,000.00 |
| Smartphone | 2 | R8,000.00 | R16,000.00 |
| Headphones | 1 | R1,000.00 | R1,000.00 |
| **Total** | | | **R29,000.00** |

The example checkout uses the simulated PayPal payment method.

> The main application demonstrates the commerce and checkout workflow. The routing and risk modules are separate components and are exercised through their respective tests or demonstrations.

# Payment routing design

## Overview

PayNest uses a configurable routing engine to select an appropriate payment provider for a transaction.

The routing engine evaluates routing rules and checks provider eligibility before selecting a provider. This avoids relying on manual provider selection for individual transactions.

The routing implementation separates:

- Routing configuration.
- Routing rules.
- Routing engine.
- Payment providers.
- Routing decisions and audit information.

## Routing rules and priority

Rules are evaluated in ascending priority order. A lower priority number means the rule is evaluated earlier. When rules have equal priority, their insertion order is preserved by stable sorting.

| Priority | Rule | Responsibility |
|---:|---|---|
| 0 | `BankSupportRule` | Determines whether at least one registered provider supports the transaction's bank. |
| 1 | `AmountRoutingRule` | Determines whether the transaction qualifies for the configured small-payment route. |
| 2 | `FallbackRule` | Determines whether an eligible alternative provider can be selected when the preferred provider cannot process the transaction. |

### Routing Rule Ordering and Dependencies

Routing rules are evaluated in ascending priority order, meaning rules with lower priority numbers execute first.

The default routing policy uses the following order:

| Priority | Rule | Responsibility |
|---:|---|---|
| 0 | `BankSupportRule` | Checks whether the provider supports the transaction's bank. |
| 1 | `AmountRoutingRule` | Determines the preferred provider based on the transaction amount. |
| 2 | `FallbackRule` | Determines whether an eligible alternative provider can be selected. |

The routing engine validates rule dependencies when it is constructed.

`FallbackRule` depends on the results of both `BankSupportRule` and `AmountRoutingRule`. Therefore, when a fallback rule is configured:

- At least one `BANK_SUPPORT` rule must be present.
- At least one `AMOUNT` rule must be present.
- Every `BANK_SUPPORT` rule must have a strictly lower priority number than every `FALLBACK` rule.
- Every `AMOUNT` rule must have a strictly lower priority number than every `FALLBACK` rule.

If either prerequisite rule is missing, or a prerequisite has an equal or higher priority than a fallback rule, the engine rejects the configuration with an `IllegalArgumentException`.

The engine does not silently reorder rules or evaluate fallback before its required information is available.

For example:

| Configuration | Result |
|---|---|
| BankSupport (0), Amount (1), Fallback (2) | Valid |
| Amount (0), BankSupport (1), Fallback (2) | Valid |
| Fallback (0), BankSupport (1), Amount (2) | Invalid |
| BankSupport (0), Fallback (1), Amount (2) | Invalid |
| BankSupport (0), Amount (2), Fallback (2) | Invalid |

Rules without fallback dependencies can be configured independently, subject to their own business requirements.

When rules have equal priorities but do not violate a fallback dependency, their insertion order is preserved by stable sorting.

This validation ensures that the written routing policy matches the engine's actual execution constraints.

### Routing decision timeline

```text
Transaction received
       |
       v
Evaluate routing rules by priority
       |
       v
BankSupportRule
       |
       v
AmountRoutingRule
       |
       v
Determine preferred provider
       |
       v
FallbackRule
       |
       v
Check and record provider availability
and bank support
       |
       v
Can preferred provider process?
       |
   +---+---+
   |       |
  Yes      No
   |       |
   v       v
Select   Evaluate eligible
provider alternative provider
           |
           v
     Alternative available?
           |
       +---+---+
       |       |
      Yes      No
       |       |
       v       v
  Select    No provider
  fallback  selected
```

### Provider selection

Provider selection is based on configured provider identifiers rather than hard-coded list positions.

The routing configuration determines provider priority and the small-payment threshold. The engine checks that a preferred provider is registered, available, and supports the transaction's bank before selecting it.

If the preferred provider cannot process the transaction, the engine can select another registered, available provider that supports the bank.

If no provider supports the bank, no provider is selected and an ineligible fallback is not attempted.

Provider ordering is deterministic. Registered providers named in `providerPriority` are considered first in that configured order, followed by the configured small-payment provider if it has not already been added. Any remaining registered providers are considered in case-insensitive alphabetical order of their provider IDs. Consequently, when several unlisted providers are eligible fallback candidates, the alphabetically first provider ID wins. Provider IDs should be unique ignoring case; duplicate identifiers are not a supported configuration.

### Routing configuration

Routing behaviour is controlled through `RoutingConfig`. Monetary thresholds are stored as `BigDecimal`; frequency and window settings are represented as decimal configuration values and converted to integer/long values at the risk-evaluation boundary.

The default policy is:

- Small-payment threshold: `R1,000.00` (inclusive).
- Small-payment preferred provider: `ProviderB`.
- Standard-payment preferred provider: the first ID in `providerPriority`, which defaults to `ProviderA`.
- Unlisted registered providers are considered after explicitly configured providers, ordered by case-insensitive provider ID.

Example configuration:

```java
config.setSmallPaymentProviderId("ProviderB");
config.setProviderPriority(List.of("ProviderA", "ProviderB"));
config.setThresholds(Map.of(
    "smallPayment", new BigDecimal("1000.00"),
    "risk.medium", new BigDecimal("5000.00"),
    "risk.high", new BigDecimal("20000.00"),
    "risk.mediumFrequency", BigDecimal.valueOf(3),
    "risk.frequency", BigDecimal.valueOf(5),
    "risk.window.minutes", BigDecimal.TEN
));
```

Provider-priority IDs must be nonblank and unique regardless of case, and the small-payment provider ID must be nonblank. Threshold keys must be nonblank and their values non-negative.

### Rule evaluation and routing context

Each routing attempt creates one `RoutingContext` containing the transaction, registered providers and `RoutingConfig`. Every configured rule receives this context through the same `RoutingRule.matches(RoutingContext)` contract.

`BankSupportRule`, `AmountRoutingRule` and `FallbackRule` own their predicates; the engine records the boolean returned by each actual `matches()` invocation and uses those results when choosing a provider. The engine does not use concrete-rule `instanceof` checks or independently recalculate the bank-support or fallback-rule predicates.

The rules are sorted by ascending priority. The amount rule establishes the preferred provider before the fallback rule is evaluated. A `BankSupportRule` must be configured: if it is absent, the engine cannot establish bank support and returns no provider rather than inventing a support result.

A missing or ineligible preferred provider is treated as unavailable: if `BankSupportRule` approves the bank and `FallbackRule` matches, the first eligible alternative in configured deterministic provider order is selected. Unsupported banks return no provider and never use fallback.

### Simulated providers

PayNest includes two simulated payment providers.

| Provider | Supported banks |
|---|---|
| ProviderA | FNB, Standard Bank |
| ProviderB | Capitec, ABSA, FNB |

Provider availability can be changed to simulate an unavailable provider and test fallback behaviour.

The providers simulate processing decisions. They do not connect to real payment networks.

## Routing design note: example decision traces

The examples below use the exact default policy: `smallPaymentProviderId = "ProviderB"`, `providerPriority = ["ProviderA", "ProviderB"]`, and `smallPayment = R1,000.00`. ProviderA supports FNB and Standard Bank; ProviderB supports Capitec, ABSA and FNB. Both providers are available unless a scenario explicitly changes availability.

### Example 1: small payment uses the configured preferred provider

- Amount: R500.00
- Bank: FNB
- Preferred provider: ProviderB (small-payment policy)
- ProviderB: registered, available and supports FNB

Rule results are `BankSupportRule=true`, `AmountRoutingRule=true`, and `FallbackRule=false`. ProviderB is selected and `fallbackUsed` is false.

### Example 2: standard payment falls back when the preferred provider is unavailable

- Amount: R2,500.00
- Bank: FNB
- Preferred provider: ProviderA (standard-payment policy)
- ProviderA: registered and supports FNB, but unavailable
- ProviderB: available and supports FNB

Rule results are `BankSupportRule=true`, `AmountRoutingRule=false`, and `FallbackRule=true`. ProviderB is selected and `fallbackUsed` is true.

A missing preferred provider follows the same fallback policy: it is treated as ineligible, and an available registered alternative that supports the bank may be selected. If no provider supports the bank, the decision has no selected provider and `fallbackUsed=false`.

## Evidence of auditability

`RouteDecision` retains the reason, ordered rule evaluations, provider checks and fallback outcome. `DecisionLogger` emits one identifiable line per decision so related details remain together when processing many attempts.

The examples below show the output format when calling `new DecisionLogger().log(decision)`; they are representative, not captured output. `<decision-id>` represents the UUID generated for that decision; the same value appears in the log prefix and audit.

**Representative output: R500.00 FNB, ProviderB preferred**

```text
[RouteDecision] decisionId = <decision-id> transactionTimestamp = 2026-12-11T10:00:00Z provider = ProviderB fallbackUsed = false reason = "Selected ProviderB as the configured preferred small-payment provider." audit = "decision.id = <decision-id>;transaction.timestamp = 2026-12-11T10:00:00Z;transaction.amount = 500;transaction.bank = FNB;BankSupportRule = true (priority = 0);AmountRoutingRule = true (priority = 1);FallbackRule = false (priority = 2);preferredProvider = ProviderB;preferredProvider.registered = true;ProviderA.supportsBank = true;ProviderA.available = true;ProviderB.supportsBank = true;ProviderB.available = true;fallback.attempted = false;fallback.succeeded = false"
```

**Representative output: R2,500.00 FNB, ProviderA unavailable**

```text
[RouteDecision] decisionId = <decision-id> transactionTimestamp = 2026-12-11T10:00:00Z provider = ProviderB fallbackUsed = true reason = "Fallback engaged because preferred provider 'ProviderA' is not eligible; selected eligible alternative 'ProviderB'." audit = "decision.id = <decision-id>;transaction.timestamp = 2026-12-11T10:00:00Z;transaction.amount = 2500;transaction.bank = FNB;BankSupportRule = true (priority = 0);AmountRoutingRule = false (priority = 1);FallbackRule = true (priority = 2);preferredProvider = ProviderA;preferredProvider.registered = true;ProviderA.supportsBank = true;ProviderA.available = false;ProviderB.supportsBank = true;ProviderB.available = true;fallback.attempted = true;fallback.provider = ProviderB;fallback.succeeded = true"
```

## Transaction risk evaluation

PayNest includes a first-pass risk evaluation component for bank-scoped payment attempts.

The risk evaluator assigns one of three risk levels:

| Risk level | Meaning |
|---|---|
| LOW | The transaction does not meet the configured medium- or high-risk conditions. |
| MEDIUM | The transaction meets the configured medium-risk condition. |
| HIGH | The transaction meets a configured high-risk condition. |

### Risk configuration

Risk evaluation uses configurable thresholds:

| Configuration key | Example value | Purpose |
|---|---:|---|
| `risk.medium` | 5,000.00 | Medium-risk amount threshold |
| `risk.high` | 20,000.00 | High-risk amount threshold |
| `risk.mediumFrequency` | 3 | Medium-risk frequency threshold |
| `risk.frequency` | 5 | High-risk frequency threshold |
| `risk.window.minutes` | 10 | Per-bank history window in minutes |

The risk evaluator considers transaction amounts and recent transaction frequency when assigning a risk level.

Risk evaluation is separate from provider routing. This separation allows transaction risk to be assessed without embedding risk-specific logic inside individual routing rules or payment providers.

> Risk classification is a simulated first-pass assessment. It is not a real fraud-detection or regulatory-compliance service.

## Testing

The project includes automated tests for the main application components.

Tests cover areas such as:

- Product catalogue operations.
- Order validation and calculations.
- Payment method behaviour.
- Payment-provider contracts.
- Provider availability and bank support.
- Routing rule evaluation.
- Routing priority and equal-priority ordering.
- Successful provider selection.
- Fallback routing, including a missing configured preferred provider.
- Unsupported-bank handling.
- Threshold changes that alter the selected provider.
- Verification that the engine uses the actual `BankSupportRule.matches()` and `FallbackRule.matches()` results.
- Single-record decision logging.
- Transaction risk evaluation.
- Fallback dependency validation and invalid priority configurations.
- Fallback provider tie-breaking, including case-insensitive alphabetical ordering for eligible providers not explicitly listed in configuration.
- Unique decision identifiers for otherwise equivalent routing decisions.
- Decision identifier and transaction timestamp logging.
- Out-of-order risk evaluation and exclusion of future-dated attempts.
- Risk-history window boundary behaviour, including the exact cutoff instant.

Run the full test suite with:

```bash
mvn clean test
```

A successful test run provides evidence that the tested components behave as expected.

The repository includes an earlier test-results screenshot, but it predates the additional tests listed above and must not be treated as verification of the current test suite. Run `mvn clean test` after these changes to generate fresh results. The current source was checked with Java 21 compilation; a fresh Maven test run was not available in the editing environment because Maven was not installed.

## Design principles

PayNest applies object-oriented design principles through separation of responsibilities and interface-based components.

- **Encapsulation:** Business data and validation are managed within their respective classes.
- **Abstraction:** Interfaces define contracts for payment providers, routing rules, and risk evaluation.
- **Polymorphism:** Different payment methods and providers implement common contracts.
- **Separation of concerns:** Routing, risk evaluation, payment processing, and order management are independent components.
- **Extensibility:** Additional providers and routing rules can be introduced through the existing interfaces and configuration approach.
- **Testability:** Components are tested independently using automated tests.