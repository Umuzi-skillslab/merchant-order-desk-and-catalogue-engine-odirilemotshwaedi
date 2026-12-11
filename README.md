# PayNest

PayNest is a lightweight Java commerce and payment simulation designed for small businesses in South Africa. It demonstrates product catalogue management, order creation, receipt generation, payment processing simulations, intelligent payment-provider routing, and transaction risk evaluation.

The project uses **Java 21** and **Maven**. Its object-oriented architecture separates domain models, services, payment methods, routing rules, payment providers, and risk evaluation.

> [!IMPORTANT]
> PayNest is an educational simulation. It does not connect to real banks or payment providers, process real financial transactions, or transfer money.

## Features

### Product catalogue
- Add and manage products.
- Retrieve products using their IDs or names.
- Maintain product information and prices.

### Order management
- Create customer orders.
- Validate product availability and order quantities.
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

## Payment routing design

### Overview

PayNest uses a configurable routing engine to select an appropriate payment provider for a transaction.

The routing engine evaluates routing rules and checks provider eligibility before selecting a provider. This avoids relying on manual provider selection for individual transactions.

The routing implementation separates:
- Routing configuration.
- Routing rules.
- Routing engine.
- Payment providers.
- Routing decisions and audit information.

### Routing rules and priority

Rules are evaluated in ascending priority order. A lower priority number means the rule is evaluated earlier. When rules have equal priority, their insertion order is preserved by stable sorting.

| Priority | Rule | Responsibility |
|---:|---|---|
| 0 | `BankSupportRule` | Determines whether at least one configured provider supports the transaction's bank. |
| 1 | `AmountRoutingRule` | Determines whether the transaction qualifies for the configured small-payment route. |
| 2 | `FallbackRule` | Determines whether an eligible alternative provider can be selected when the preferred provider cannot process the transaction. |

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
FallbackRule
        |
        v
Determine preferred provider
        |
        v
Check provider availability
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

### Routing configuration

Routing behaviour is controlled through `RoutingConfig`.

Example configuration:

```java
config.setProviderPriority(
    List.of("ProviderB", "ProviderA")
);

config.setThresholds(Map.of(
    "smallPayment", 1000.0,
    "risk.medium", 5000.0,
    "risk.high", 20000.0,
    "risk.frequency", 5.0
));
```

The configuration supports:
- Provider priority.
- Small-payment threshold.
- Medium-risk threshold.
- High-risk threshold.
- Transaction-frequency threshold.

Configuration values are validated to prevent invalid provider identifiers, blank threshold keys, and negative or non-finite threshold values.

### Simulated providers

PayNest includes two simulated payment providers.

| Provider | Supported banks |
|---|---|
| ProviderA | FNB, Standard Bank |
| ProviderB | Capitec, ABSA, FNB |

Provider availability can be changed to simulate an unavailable provider and test fallback behaviour.

The providers simulate processing decisions. They do not connect to real payment networks.

## Routing design note: example decision traces

The following traces illustrate the intended routing behaviour. They assume ProviderA is the preferred provider for the examples, ProviderB supports FNB, and the small-payment threshold includes R500.00.

### Example 1: Successful primary-provider routing

**Transaction details**

- Transaction amount: R500.00
- Bank: FNB
- ProviderA: Available and supports FNB
- ProviderB: Available and supports FNB

| Evaluation | Result |
|---|---|
| `BankSupportRule` | Passed |
| `AmountRoutingRule` | Passed |
| `FallbackRule` | Not required |
| ProviderA availability | Available |
| ProviderA bank support | Supported |
| Selected provider | ProviderA |
| Fallback used | No |

**Outcome:** ProviderA is selected because it is available and supports the transaction's bank. No fallback is necessary.

### Example 2: Fallback-provider routing

**Transaction details**

- Transaction amount: R500.00
- Bank: FNB
- ProviderA: Unavailable
- ProviderB: Available and supports FNB

| Evaluation | Result |
|---|---|
| `BankSupportRule` | Passed |
| `AmountRoutingRule` | Passed |
| `FallbackRule` | Passed |
| ProviderA availability | Unavailable |
| ProviderB availability | Available |
| ProviderB bank support | Supported |
| Selected provider | ProviderB |
| Fallback used | Yes |

**Outcome:** ProviderA cannot process the transaction because it is unavailable. ProviderB is selected as an eligible alternative.

### Unsupported-bank protection

When no configured provider supports a transaction's bank, the routing engine does not select a provider or attempt an ineligible fallback.

This prevents a transaction from being routed to a provider that cannot support the customer's bank.

## Evidence of auditability

PayNest uses `RouteDecision` to preserve information about the routing process.

The decision information is intended to explain:
- Which routing rules were evaluated.
- The result of each rule evaluation.
- Which providers were checked.
- Provider availability and bank-support results.
- Whether fallback was attempted.
- Whether fallback was successful.
- Which provider was selected.

### Illustrative audit output

The following examples show the type of information an audit record should communicate. They are illustrative structured strings, not guaranteed verbatim application logs.

**Successful primary-provider routing**

```text
Transaction: TXN-001
Amount: R500.00
Bank: FNB

Rule evaluations:
  BankSupportRule=true
  AmountRoutingRule=true
  FallbackRule=false

Provider checks:
  ProviderA: available=true, supportsBank=true

Selected provider: ProviderA
Fallback attempted: false
Fallback used: false
```

**Successful fallback routing**

```text
Transaction: TXN-002
Amount: R500.00
Bank: FNB

Rule evaluations:
  BankSupportRule=true
  AmountRoutingRule=true
  FallbackRule=true

Provider checks:
  ProviderA: available=false, supportsBank=true
  ProviderB: available=true, supportsBank=true

Selected provider: ProviderB
Fallback attempted: true
Fallback used: true
```

The actual audit output should be taken from the application's `RouteDecision` or `DecisionLogger` implementation when demonstrating execution.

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
| `risk.frequency` | 5.0 | Transaction-frequency threshold |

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
- Fallback routing.
- Unsupported-bank handling.
- Transaction risk evaluation.

Run the full test suite with:

```bash
mvn clean test
```

A successful test run provides evidence that the tested components behave as expected.

## Design principles

PayNest applies object-oriented design principles through separation of responsibilities and interface-based components.

- **Encapsulation:** Business data and validation are managed within their respective classes.
- **Abstraction:** Interfaces define contracts for payment providers, routing rules, and risk evaluation.
- **Polymorphism:** Different payment methods and providers implement common contracts.
- **Separation of concerns:** Routing, risk evaluation, payment processing, and order management are independent components.
- **Extensibility:** Additional providers and routing rules can be introduced through the existing interfaces and configuration approach.
- **Testability:** Components are tested independently using automated tests.
