# PayNest

PayNest is a lightweight Java commerce and payment simulation for small
businesses in South Africa. It demonstrates catalogue management, order
creation, receipt generation, checkout payment methods, provider routing, and
transaction risk evaluation.

The project uses Maven and Java 21. Its object-oriented design separates domain
models, services, payment implementations, routing rules, providers, and risk
evaluation.

> [!IMPORTANT]
> PayNest is a simulation only. It does not connect to banks or payment
> providers, process real payments, or transfer money.

## Features

- Product catalogue with ID and name lookup
- Validated customer orders and quantities
- `BigDecimal` money calculations
- ZAR receipt rendering
- Card, EFT, PayPal, and digital-wallet payment methods
- Provider routing with ascending rule priority
- Stable insertion order for equal-priority rules
- Configurable provider priority
- Provider availability and bank-support checks
- Unsupported-bank protection before fallback
- Rule evaluation and provider-check audit records
- Low, medium, and high transaction-risk classification
- Input validation and extensible interfaces

## Requirements

- JDK 21
- Maven 3.9 or newer
- Git

## Getting Started

```bash
git clone https://github.com/Umuzi-skillslab/merchant-order-desk-and-catalogue-engine-odirilemotshwaedi.git
cd merchant-order-desk-and-catalogue-engine-odirilemotshwaedi

mvn compile
mvn exec:java
```

The sample application creates a catalogue, builds an order, prints a receipt,
and checks out using the simulated PayPal payment method.

Routing and risk evaluation are separate modules and are not invoked by the
main entry point.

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

## Project Structure

```text
src/
├── main/java/com/paynest/
│   ├── app/          # Main application entry point
│   ├── config/       # Provider priority and routing/risk thresholds
│   ├── domain/       # Customers, orders, products, and transactions
│   ├── helperMethod/ # Shared helpers
│   ├── payment/      # Checkout payment methods
│   ├── providers/    # Simulated ProviderA and ProviderB
│   ├── risk/         # Risk configuration and evaluation
│   ├── routing/      # Routing engine and decisions
│   ├── rules/        # Bank, amount, and fallback rules
│   └── service/      # Catalogue, order, and receipt services
└── test/java/com/paynest/
    ├── config/
    ├── providers/
    ├── risk/
    ├── routing/
    ├── rules/
    ├── payment/
    └── service/
```

## Routing

`DefaultRoutingEngine` accepts:

- A list of `RoutingRule` implementations
- A list of `PaymentProvider` implementations
- An optional `RoutingConfig`

The default constructor uses a new `RoutingConfig`. A custom configuration can
be supplied with the three-argument constructor:

```java
RoutingEngine engine = new DefaultRoutingEngine(
        List.of(
                new BankSupportRule(0),
                new AmountRoutingRule(1, config),
                new FallbackRule(2)),
        List.of(new ProviderA(), new ProviderB()),
        config);
```

### Rule evaluation

Rules are sorted by ascending `priority()`. Java's stable list sort preserves
the original insertion order for equal-priority rules.

The engine records each rule evaluation in `RouteDecision.getAppliedRules()`.
The audit entry uses the rule's `ruleName()` and the matched result:

```text
BankSupportRule = true (priority = 0)
AmountRoutingRule = true (priority = 1)
FallbackRule = false (priority = 2)
```

`BankSupportRule` checks whether at least one registered provider supports the
transaction bank. `AmountRoutingRule` compares the transaction amount with the
configured `smallPayment` threshold. `FallbackRule` checks whether the primary
provider cannot route the transaction and another provider can.

`BankSupportRule` accepts an optional provider list for standalone use:

```java
List<PaymentProvider> providers =
        List.of(new ProviderA(), new ProviderB());

RoutingRule bankSupportRule =
        new BankSupportRule(0, providers);
```

The engine evaluates `BankSupportRule` and `FallbackRule` against its own
provider list. It does not mutate their internal provider lists. The
`FallbackRule` constructor follows the same provider-list pattern.

### Provider selection

Provider ordering is determined by `RoutingConfig`:

1. The configured small-payment provider is added first.
2. Providers in `getProviderPriority()` are added in configured order.
3. Remaining providers are appended in case-insensitive provider-ID order.

The preferred provider is selected from the ordered list:

- Small-value transactions prefer `getSmallPaymentProviderId()`.
- Standard-value transactions prefer the first ID in
  `getProviderPriority()`.

The engine evaluates every ordered provider for bank support and availability.
The preferred provider is selected when it supports the transaction bank and
is available. If it cannot process the transaction, the engine can select the
first eligible alternative provider.

Provider checks are appended to the route audit:

```text
ProviderA.supportsBank = true
ProviderA.available = true
```

Provider-list order does not determine preferred-provider selection when the
configured priority contains a provider ID.

### Unsupported banks and fallback

If no provider supports the transaction bank, the engine returns no provider
and does not attempt fallback.

`RouteDecision.isFallbackUsed()` is true only when:

- The preferred provider cannot process the transaction
- The fallback rule matches
- Another eligible provider was selected

The fallback rule is evaluated and recorded as part of the rule audit. Its
match result is not a separate provider-failover audit entry.

Fallback execution is recorded separately:

```text
Fallback attempted = true
Fallback succeeded = true
Fallback provider selected = ProviderB
```

## Routing Configuration

`RoutingConfig` provides provider priority and threshold values.

```java
RoutingConfig config = new RoutingConfig();

config.setProviderPriority(
        List.of("ProviderB", "ProviderA"));

config.setThresholds(
        Map.of(
                "smallPayment", 1_000.0,
                "risk.medium", 5_000.0,
                "risk.high", 20_000.0,
                "risk.frequency", 5.0));
```

Configuration validation requires:

- Nonblank provider IDs
- Finite, non-negative threshold values
- A nonblank threshold key

The default thresholds are:

| Key | Default |
|---|---:|
| `smallPayment` | 1,000 |
| `risk.medium` | 5,000 |
| `risk.high` | 20,000 |
| `risk.frequency` | 5 |

## Providers

`PaymentProvider` defines:

- `process(Transaction)`
- `isAvailable()`
- `getProviderId()`
- `supportsBank(String)`

`ProviderA` supports FNB and Standard Bank. `ProviderB` supports Capitec,
ABSA, and FNB.

Providers are available by default. Availability can be changed with
`setAvailable(boolean)`.

```java
ProviderA providerA = new ProviderA();
providerA.setAvailable(false);
```

## Risk Evaluation

`BasicRiskEvaluator` implements `RiskEvaluator` and returns `LOW`, `MEDIUM`,
or `HIGH`.

The evaluator reads the `risk.medium`, `risk.high`, and `risk.frequency`
thresholds from `RoutingConfig`. A transaction is classified as:

- `HIGH` when its amount reaches the high threshold or recent frequency reaches
  the configured frequency threshold
- `MEDIUM` when its amount reaches the medium threshold
- `LOW` otherwise

The evaluator maintains a recent-transaction deque and removes attempts older
than ten minutes.

```java
RoutingConfig config = new RoutingConfig();
RiskEvaluator evaluator = new BasicRiskEvaluator(config);

RiskLevel level = evaluator.evaluate(transaction);
```

## Testing

Run the complete test suite:

```bash
mvn clean test
```

Compile main and test sources without running tests:

```bash
mvn test-compile
```

The test suite covers:

- Product, order, and receipt behavior
- Payment-method behavior
- Provider availability, processing, and bank support
- Routing configuration validation
- Rule priority and stable insertion order
- Provider priority and provider-list-order independence
- Small-value and standard-value routing
- Unsupported-bank handling
- Fallback routing and provider availability
- Routing audit records
- Risk thresholds and null-input validation
