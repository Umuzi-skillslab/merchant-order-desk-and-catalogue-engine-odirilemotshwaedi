# PayNest

PayNest is a lightweight Java commerce and payment simulation for small businesses in South Africa. It demonstrates catalogue management, order creation, receipt generation, checkout payment methods, provider routing, and transaction risk evaluation.

The project uses Maven and Java 21. Its object-oriented design separates domain models, services, payment implementations, routing rules, and simulated providers.

> [!IMPORTANT]
> PayNest is a simulation only. It does not connect to banks or payment providers, process real payments, or transfer money.

## Features

- **Product catalogue** - Add products and look them up by ID or name.
- **Order management** - Create customer orders and add validated quantities.
- **Accurate money calculations** - Use `BigDecimal` instead of floating-point values for prices and totals.
- **Receipt rendering** - Format ZAR receipts with South African Rand currency output.
- **Interchangeable payment methods**:
  - Card
  - Electronic Funds Transfer (EFT)
  - PayPal
  - Digital Wallet
- **Provider routing** - Evaluate routing rules, validate configured bank support, and select an eligible provider by provider ID.
- **Routing priority** - Execute rules in ascending priority order while preserving insertion order for rules with equal priority.
- **Provider selection tie-breaking** - Resolve matching provider-routing candidates with equal priority using alphabetical provider ID ordering.
- **Fallback routing** - Attempt the configured fallback provider when the primary provider cannot be used or an explicit fallback routing rule matches. Unsupported banks do not trigger fallback.
- **Routing audit trail** - Record rule evaluations, provider checks, and fallback execution separately.
- **Risk evaluation** - Classify transactions as low, medium, or high risk using amount and recent-frequency thresholds.
- **Input validation** - Reject missing products and invalid quantities.
- **Extensible architecture** - Checkout, routing, risk evaluation, and providers depend on interfaces or abstractions.

## Requirements

- JDK 21
- Maven 3.9 or newer
- Git

## Getting Started

```bash
# Clone the repository
git clone https://github.com/Umuzi-skillslab/merchant-order-desk-and-catalogue-engine-odirilemotshwaedi.git

cd merchant-order-desk-and-catalogue-engine-odirilemotshwaedi

# Compile the application
mvn compile

# Start the application
mvn exec:java
```

The sample application creates a catalogue, builds an order for a customer, prints the receipt, and checks out using the simulated PayPal implementation.

Routing and risk evaluation are separate modules and are not invoked by the main entry point.

### Example output

The receipt headings may appear in bold in terminals that support ANSI formatting.

```text
        PayNest
----------------------------------------
Order Number: 1
Customer Name: John Doe
Customer Email: john.doe@example.com
----------------------------------------
        Order Items
----------------------------------------
Laptop x (Qty)1 = R12 000,00
Smartphone x (Qty)2 = R16 000,00
Headphones x (Qty)1 = R1 000,00
----------------------------------------
Grand Total: R29 000,00
----------------------------------------
        Payment
----------------------------------------
Processing PayPal payment for R29 000,00
Payment successful via PAYPAL
Amount: R29 000,00
Order #1 completed successfully via PAYPAL
```

## Project structure

```text
PayNest/
├── src/
│   ├── main/java/com/paynest/
│   │   ├── app/          # Main application entry point
│   │   ├── config/       # Routing configuration
│   │   ├── domain/       # Customers, orders, products, and transactions
│   │   ├── helperMethod/ # Shared helpers such as currency formatting
│   │   ├── payment/      # Checkout payment methods
│   │   ├── providers/    # Simulated payment providers A and B
│   │   ├── risk/         # Risk thresholds and evaluation
│   │   ├── routing/      # Routing engine and route decisions
│   │   ├── rules/        # Bank support, amount, and fallback rules
│   │   └── service/      # Catalogue, order, and receipt services
│   └── test/java/com/paynest/
│       ├── providers/
│       ├── risk/
│       ├── routing/
│       ├── rules/
│       ├── payment/
│       └── service/
├── pom.xml
└── README.md
```

## Design notes

### Catalogue, orders, and payments

- Product prices and order totals use `BigDecimal` to avoid floating-point money calculations.
- Order items validate that products are present and quantities are positive.
- The catalogue validates products and returns `Optional` for lookups that may not find a match.
- Receipt rendering returns a string; the application is responsible for printing it.
- Payment implementations share the `PaymentMethod` interface.
- Checkout depends on `PaymentMethod`, not concrete payment classes.
- To add a new payment rail, create a class that implements `PaymentMethod` and wire that implementation into `PayNestApplication`.

### Routing architecture

- Routing rules are represented by the `RoutingRule` abstraction.
- The routing engine evaluates rules in ascending priority order.
- Equal-priority rule evaluations preserve their original insertion order.
- Provider selection is performed using configured provider IDs rather than provider-list positions.
- When matching provider-routing candidates have equal priority, alphabetical provider ID ordering determines the selected candidate.
- `RouteDecision` records ordered rule evaluations, provider availability checks, provider bank-support checks, and fallback execution details separately.
- Rule evaluations contain only actual routing-rule results. Provider failover is an engine action and is not recorded as a routing rule.
- Fallback execution records whether fallback was attempted, its outcome, and whether a fallback provider was successfully selected.
- `RoutingConfig` stores routing policy and maps provider IDs to immutable `ProviderConfig` entries.
- `ProviderConfig` defines which banks each provider supports and normalizes configured bank names to uppercase.
- `BankSupportRule` evaluates provider eligibility using `ProviderConfig` rather than provider-specific logic.

### Provider configuration and eligibility

- A matching amount rule attempts the configured primary provider first, provided it is registered, available, and configured for the transaction bank.
- If the primary provider cannot be used, the engine attempts the configured fallback provider, provided the transaction bank is supported by at least one configured provider.
- The configured fallback provider is selected only when it is registered, available, and eligible for the transaction bank.
- Unsupported banks do not trigger fallback.
- Adding a provider requires a provider implementation, a `ProviderConfig` entry, and a routing policy assignment. Transaction and risk models remain independent of provider identity.

## Smart routing policy

`RoutingConfig` stores:

- Amount threshold
- Primary provider ID
- Fallback provider ID
- A map of provider IDs to immutable `ProviderConfig` entries

`ProviderConfig` contains:

- Provider ID
- Supported-bank set

`ProviderConfig` is the authoritative source of provider bank eligibility during routing decisions.

Configured bank names are normalized to uppercase during configuration construction.

### Rule priority and execution order

Rules run in ascending `priority()` order, with lower numbers evaluated first.

| Priority | Rule | Responsibility |
|---:|---|---|
| 0 | `BankSupportRule` | Checks whether the transaction bank is supported by at least one configured provider. |
| 1 | `AmountRoutingRule` | Matches when the transaction amount is at or below the configured threshold. |
| 2 | `FallbackRule` | Matches when the bank is supported and the primary amount rule did not match. |

#### Equal-priority rule execution

When two or more rules have the same priority:

- Their original insertion order must be preserved.
- The engine must not introduce an alphabetical or rule-name tie-breaker that changes their evaluation order.
- Each rule's `matches()` method must be evaluated in the expected order.

This ensures deterministic and predictable rule evaluation.

#### Provider selection tie-breaking

Rule evaluation order and provider selection order are separate concerns.

When multiple matching provider-routing candidates have equal priority:

1. Compare their priority values.
2. Prefer the candidate with the lower priority value.
3. If priorities are equal, compare provider IDs alphabetically.
4. Select the eligible provider according to the configured routing policy.

For example, if `ProviderA` and `ProviderB` both have matching candidates at priority `1`, `ProviderA` is selected even if the `ProviderB` candidate appears first in the supplied list.

Provider selection must not depend on the order in which provider implementations are registered.

### Primary provider eligibility

The configured primary provider is selected only if it is:

- Registered.
- Available.
- Configured to support the transaction bank.

### Fallback provider eligibility

The configured fallback provider is selected only if it is:

- Registered.
- Available.
- Configured to support the transaction bank.

The configured fallback provider is not a universal fallback for unsupported banks. Bank eligibility is established first. If no configured provider supports the transaction bank, the engine returns no selected provider and does not attempt fallback.

Fallback routing can occur in either of these situations:

- The primary amount-routing rule does not match and the explicit `FallbackRule` matches.
- The primary provider cannot be used because it is unavailable, unregistered, or does not support the transaction bank.

If fallback routing is attempted but the fallback provider is missing, unavailable, or does not support the bank, the decision selects `NONE`.

### Custom routing rules

The routing engine supports supplied `RoutingRule` implementations.

Custom rules should be evaluated according to their declared priorities, even when the rule collection does not contain a `BankSupportRule`.

Bank eligibility remains a separate requirement for selecting a payment provider. The absence of a bank-support rule must not automatically prevent custom rule evaluation, but it must not bypass provider eligibility checks when a provider is selected.

### Fallback audit fields

The audit fields distinguish between:

- `fallbackAttempted` - Whether the engine entered the fallback path.
- `fallbackOutcome` - The result of the fallback attempt.
- `fallbackUsed` - Whether a fallback provider was successfully selected.
- `fallbackAction` - A readable description of the fallback action.

Possible fallback outcomes include:

| Outcome | Meaning |
|---|---|
| `NOT_ATTEMPTED` | The fallback path was not entered. |
| `SELECTED` | The fallback provider was successfully selected. |
| `PROVIDER_NOT_CONFIGURED` | The configured fallback provider was not registered. |
| `PROVIDER_UNAVAILABLE` | The registered fallback provider was unavailable. |
| `BANK_NOT_SUPPORTED` | The fallback provider did not support the transaction bank. |

`fallbackUsed` is `true` only when the fallback provider is successfully selected. An unsuccessful fallback attempt has `fallbackAttempted=true` and `fallbackUsed=false`.

Rule evaluations and provider failover actions are recorded separately. `ProviderFailover` is not a routing rule and must not be added to `appliedRules`.

## Current routing model

The routing policy currently supports a configured primary provider and a configured fallback provider. Provider eligibility is configuration-driven through `ProviderConfig` entries.

Expanding routing beyond the primary/fallback model would require extending the routing policy implementation.

## Reproducible routing examples

Every example uses rules at priorities `0`, `1`, and `2`: `BankSupportRule`, `AmountRoutingRule`, and `FallbackRule`.

Timestamps are included for reproducibility; routing does not use them.

The test fixtures use these configurations:

| Config | Threshold | Provider A banks | Provider B banks | Primary ID | Fallback ID |
|---|---:|---|---|---|---|
| Standard | `1000` | `FNB` | `CAPITEC` | `ProviderA` | `ProviderB` |
| Shared-FNB | `1000` | `FNB` | `FNB` | `ProviderA` | `ProviderB` |

### 1. Low amount, primary provider available

- Config: Standard
- Transaction: amount `500`, bank `FNB`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A registered and available; Provider B not registered

Expected decision:

```text
[RouteDecision] provider=ProviderA rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] providerChecks=[ProviderA.available=true, ProviderA.supportsBank=true] fallbackAttempted=false fallbackOutcome=NOT_ATTEMPTED fallbackUsed=false fallbackAction=not-attempted reason=Primary policy matched: amount 500 is at or below the configured threshold; ProviderA selected.
```

### 2. Unsupported bank

- Config: Standard
- Transaction: amount `500`, bank `UNSUPPORTED_BANK`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A and Provider B registered and available; neither supports this bank

Expected decision:

```text
[RouteDecision] provider=NONE rules=[BankSupportRule=false, AmountRoutingRule=true, FallbackRule=false] providerChecks=[] fallbackAttempted=false fallbackOutcome=NOT_ATTEMPTED fallbackUsed=false fallbackAction=not-attempted reason=Bank 'UNSUPPORTED_BANK' is not supported by any provider.
```

The amount rule can match independently, but the unsupported-bank check prevents provider selection and fallback execution.

### 3. Amount-rule fallback

- Config: Shared-FNB
- Transaction: amount `10000`, bank `FNB`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A and Provider B registered and available

Expected decision:

```text
[RouteDecision] provider=ProviderB rules=[BankSupportRule=true, AmountRoutingRule=false, FallbackRule=true] providerChecks=[ProviderB.available=true, ProviderB.supportsBank=true] fallbackAttempted=true fallbackOutcome=SELECTED fallbackUsed=true fallbackAction=attempted; selected ProviderB reason=No primary amount rule matched. Fallback provider ProviderB selected.
```

### 4. Provider A unavailable

- Config: Shared-FNB
- Transaction: amount `500`, bank `FNB`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A registered but unavailable; Provider B registered and available

Expected decision:

```text
[RouteDecision] provider=ProviderB rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] providerChecks=[ProviderA.available=false, ProviderA.supportsBank=true, ProviderB.available=true, ProviderB.supportsBank=true] fallbackAttempted=true fallbackOutcome=SELECTED fallbackUsed=true fallbackAction=attempted; selected ProviderB reason=Primary provider ProviderA was unavailable or unsupported for bank FNB. Fallback provider ProviderB selected.
```

`FallbackRule=false` is correct in this case because the primary amount rule matched. Provider failover is a separate engine action.

### 5. Bank supported only by Provider B

- Config: Standard
- Transaction: amount `500`, bank `CAPITEC`, timestamp `2026-12-08T12:00:00Z`
- Availability: Both providers registered and available; only Provider B supports `CAPITEC`

Expected decision:

```text
[RouteDecision] provider=ProviderB rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] providerChecks=[ProviderA.available=true, ProviderA.supportsBank=false, ProviderB.available=true, ProviderB.supportsBank=true] fallbackAttempted=true fallbackOutcome=SELECTED fallbackUsed=true fallbackAction=attempted; selected ProviderB reason=Primary provider ProviderA was unavailable or unsupported for bank CAPITEC. Fallback provider ProviderB selected.
```

### 6. Fallback provider does not support the bank

- Config: Standard
- Transaction: amount `500`, bank `FNB`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A unavailable; Provider B available, but configured only for CAPITEC

Expected decision:

```text
[RouteDecision] provider=NONE rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] providerChecks=[ProviderA.available=false, ProviderA.supportsBank=true, ProviderB.available=true, ProviderB.supportsBank=false] fallbackAttempted=true fallbackOutcome=BANK_NOT_SUPPORTED fallbackUsed=false fallbackAction=attempted; bank-not-supported reason=Primary provider ProviderA was unavailable or unsupported for bank FNB. Fallback attempt failed: bank not supported.
```

### 7. Fallback provider unavailable

- Config: Shared-FNB
- Transaction: amount `500`, bank `FNB`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A and Provider B registered but both unavailable

Expected decision:

```text
[RouteDecision] provider=NONE rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] providerChecks=[ProviderA.available=false, ProviderA.supportsBank=true, ProviderB.available=false, ProviderB.supportsBank=true] fallbackAttempted=true fallbackOutcome=PROVIDER_UNAVAILABLE fallbackUsed=false fallbackAction=attempted; provider-unavailable reason=Primary provider ProviderA was unavailable or unsupported for bank FNB. Fallback attempt failed: provider unavailable.
```

### 8. Fallback provider not registered

- Config: Shared-FNB
- Transaction: amount `500`, bank `FNB`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A registered but unavailable; Provider B configured in `RoutingConfig` but not registered in the engine

Expected decision:

```text
[RouteDecision] provider=NONE rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] providerChecks=[ProviderA.available=false, ProviderA.supportsBank=true, ProviderB.available=not-configured, ProviderB.supportsBank=false (provider-not-configured)] fallbackAttempted=true fallbackOutcome=PROVIDER_NOT_CONFIGURED fallbackUsed=false fallbackAction=attempted; provider-not-configured reason=Primary provider ProviderA was unavailable or unsupported for bank FNB. Fallback attempt failed: provider not configured.
```

Each trace includes the transaction inputs, provider configuration, availability state, ordered rule evaluations, provider eligibility checks, and fallback execution outcome.

Rule evaluations are kept separate from provider failover actions. When fallback is attempted, the audit records the attempt and its outcome, regardless of whether a fallback provider is successfully selected.

## Risk policy

`BasicRiskEvaluator` maps each transaction to LOW, MEDIUM, or HIGH using:

- **LOW**: Below the medium amount threshold and below the high-frequency threshold.
- **MEDIUM**: Amount at or above the medium threshold but below the high threshold.
- **HIGH**: Amount at or above the high threshold or bank frequency at or above the configured threshold inside the history window.
- Risk evaluation uses configurable transaction-amount thresholds and a configurable transaction-history window.
- Recent transaction frequency is evaluated within the configured history window supplied by `RiskConfig` and `TransactionHistoryProvider`.

## Testing

Run the complete automated test suite:

```bash
mvn clean test
```

Compile the main and test sources without running tests:

```bash
mvn test-compile
```

The automated test suite covers:

- Product and order validation
- Receipt generation
- Payment-method behaviour
- Provider availability and processing
- Provider configuration validation
- Provider configuration eligibility checks
- Bank-support rules
- Amount-routing rules
- Routing priority ordering
- Ascending priority evaluation
- Equal-priority rule evaluation with insertion-order preservation
- Equal-priority provider selection using alphabetical provider ID tie-breaking
- Custom routing-rule evaluation
- Provider failover scenarios
- Fallback-provider eligibility validation
- Provider selection independent of provider-list order
- Unsupported-bank handling
- Routing audit trails and provider-check recording
- Fallback attempt and outcome tracking
- Risk evaluation
- Transaction-frequency analysis
- Risk configuration validation

A successful `mvn clean test` run should be used to verify the final implementation before submission.
