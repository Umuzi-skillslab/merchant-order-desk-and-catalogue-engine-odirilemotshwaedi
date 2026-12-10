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
- **Provider routing** - Match configured provider bank support and amount rules, then select an available provider by provider ID.
- **Fallback routing** - Select a configured fallback provider when the primary provider cannot be used because it is unavailable, does not support the transaction bank, or no primary routing decision can be completed.
- **Risk evaluation** - Classify transactions as low, medium, or high risk using amount and recent-frequency thresholds.
- **Input validation** - Reject missing products and invalid quantities.
- **Extensible architecture** - Checkout, routing, risk evaluation, and providers depend on interfaces or abstractions. New providers can be added by implementing PaymentProvider and registering a corresponding ProviderConfig entry without changing the transaction or risk model.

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
├── main/java/com/paynest/
│   ├── app/          # Main application entry point
│   ├── config/       # Routing configuration
│   ├── domain/       # Customers, orders, products, and transactions
│   ├── helperMethod/ # Shared helpers such as currency formatting
│   ├── payment/      # Checkout payment methods
│   ├── providers/    # Simulated payment providers A and B
│   ├── risk/         # Risk thresholds and evaluation
│   ├── routing/      # Routing engine and route decisions
│   ├── rules/        # Bank support, amount, and fallback rules
│   └── service/      # Catalogue, order, and receipt services
└── test/java/com/paynest/
    ├── providers/
    ├── risk/
    ├── routing/
    ├── rules/
    ├── payment/
    └── service/
├── pom.xml
└── README.md
```

## Design notes

- Product prices and order totals use BigDecimal to avoid floating-point money calculations.
- Order items validate that products are present and quantities are positive.
- The catalogue validates products and returns Optional for lookups that may not find a match.
- Receipt rendering returns a string; the application is responsible for printing it.
- Payment implementations share the PaymentMethod interface.
- Checkout depends on PaymentMethod, not concrete payment classes.
- To add a new payment rail, create a class that implements PaymentMethod and wire that implementation into PayNestApplication.
- Routing rules are sorted in ascending priority order.
- RouteDecision records rule results, provider availability checks, provider bank-support checks, provider failover events, and the actual fallback action.
- RoutingConfig stores routing policy and maps provider IDs to immutable ProviderConfig entries.
- ProviderConfig defines which banks each provider supports and normalizes configured bank names to uppercase.
- BankSupportRule evaluates provider eligibility using ProviderConfig rather than provider-specific logic.
- Provider selection is performed by provider ID and does not depend on list position.
- A matching amount rule attempts the configured primary provider first, provided it is registered and available. Bank eligibility is evaluated using the corresponding ProviderConfig entry.
- A configured fallback provider is selected only when it is registered and available. Bank eligibility is evaluated using the corresponding ProviderConfig entry.
- Risk evaluation uses RiskConfig thresholds and TransactionHistoryProvider.
- Adding a provider requires a provider implementation, a ProviderConfig entry, and a routing policy assignment. Transaction and risk models remain independent of provider identity.

### Smart routing policy

RoutingConfig stores:

- amount threshold
- primary provider ID
- fallback provider ID
- a map of provider IDs to immutable ProviderConfig entries

ProviderConfig contains:

- provider ID
- supported-bank set

ProviderConfig is the authoritative source of provider bank eligibility during routing decisions.

Configured bank names are normalized to uppercase during configuration construction.

Rules run in ascending priority() order (lower numbers first):

1. Priority 0: BankSupportRule accepts a transaction if the bank exists in at least one configured ProviderConfig entry.
2. Priority 1: AmountRoutingRule matches when the transaction amount is at or below the configured threshold.
3. Priority 2: FallbackRule matches only when the bank is supported and the primary amount rule did not match.

Provider selection is determined by configured provider ID, never provider list position.

The configured primary provider is selected only if it is:

- registered
- available
- configured for the transaction bank

The configured fallback provider is selected only if it is:

- registered
- available
- configured for the transaction bank

The configured fallback provider is not a universal fallback. Any provider selected as a fallback must be registered, available, and eligible for the transaction bank according to its ProviderConfig entry.

If fallback routing is attempted but no eligible fallback provider is available, the decision selects NONE and records fallbackUsed=true. This indicates that fallback routing was reached even though no provider could ultimately be selected.

ProviderFailover=true indicates that routing selected or attempted to select a provider other than the configured primary provider due to availability or eligibility constraints.

### Current routing model

The routing policy currently supports a configured primary provider and a configured fallback provider. Provider eligibility is configuration-driven through ProviderConfig entries. Expanding routing beyond the primary/fallback model would require extending the routing policy implementation.

#### Reproducible routing examples

Every example uses rules at priorities `0`, `1`, and `2`: `BankSupportRule`,
`AmountRoutingRule`, and `FallbackRule`. Timestamps are included for
reproducibility; routing does not use them.

The test fixtures use these configurations:

| Config | Threshold | Provider A banks | Provider B banks | Primary ID | Fallback ID |
|---|---:|---|---|---|---|
| Standard | `1000` | `FNB` | `CAPITEC` | `ProviderA` | `ProviderB` |
| Shared-FNB | `1000` | `FNB` | `FNB` | `ProviderA` | `ProviderB` |

**Low amount, primary provider available**

- Config: Standard
- Transaction: amount `500`, bank `FNB`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A registered and available; Provider B not registered

```text
[RouteDecision] provider=ProviderA rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] providerChecks=[ProviderA.available=true, ProviderA.supportsBank=true] fallbackAction=not-used fallback=false reason=Primary policy matched: amount 500 is at or below the configured threshold; ProviderA selected.
```

**Unsupported bank**

- Config: Standard
- Transaction: amount `500`, bank `UNSUPPORTED_BANK`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A and Provider B registered and available; neither supports this bank

```text
[RouteDecision] provider=NONE rules=[BankSupportRule=false, AmountRoutingRule=true, FallbackRule=false] providerChecks=[] fallbackAction=not-used fallback=false reason=Bank 'UNSUPPORTED_BANK' is not supported by any provider.
```

**Amount-rule fallback**

- Config: Shared-FNB
- Transaction: amount `10000`, bank `FNB`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A and Provider B registered and available

```text
[RouteDecision] provider=ProviderB rules=[BankSupportRule=true, AmountRoutingRule=false, FallbackRule=true, ProviderFailover=true] providerChecks=[ProviderB.available=true, ProviderB.supportsBank=true] fallbackAction=ProviderB fallback=true reason=No primary amount rule matched and ProviderA is not selected. Fallback ProviderB engaged.
```

**Provider A unavailable**

- Config: Shared-FNB
- Transaction: amount `500`, bank `FNB`, timestamp `2026-12-08T12:00:00Z`
- Availability: Provider A registered but unavailable; Provider B registered and available

```text
[RouteDecision] provider=ProviderB rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false, ProviderFailover=true] providerChecks=[ProviderA.available=false, ProviderA.supportsBank=true, ProviderB.available=true, ProviderB.supportsBank=true] fallbackAction=ProviderB fallback=true reason=ProviderA unavailable or unsupported for bank FNB. Fallback ProviderB engaged.
```

**Bank supported only by Provider B**

- Config: Standard
- Transaction: amount `500`, bank `CAPITEC`, timestamp `2026-12-08T12:00:00Z`
- Availability: Both providers registered and available; only Provider B supports `CAPITEC`

```text
[RouteDecision] provider=ProviderB rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false, ProviderFailover=true] providerChecks=[ProviderA.available=true, ProviderA.supportsBank=false, ProviderB.available=true, ProviderB.supportsBank=true] fallbackAction=ProviderB fallback=true reason=ProviderA unavailable or unsupported for bank CAPITEC. Fallback ProviderB engaged.
```

**Fallback provider does not support the bank**

- Config: Standard
- Transaction: amount 500, bank FNB, timestamp 2026-12-08T12:00:00Z
- Availability: Provider A unavailable; Provider B available, but configured only for CAPITEC

```text
[RouteDecision] provider=NONE rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false, ProviderFailover=true] providerChecks=[ProviderA.available=false, ProviderA.supportsBank=true, ProviderB.available=true, ProviderB.supportsBank=false] fallbackAction=not-selected fallback=true reason=No primary provider qualified and no eligible fallback provider was available.
```

Each trace includes the inputs, provider configuration, availability state,
ordered rule results, eligibility checks, and selected fallback action.

### Risk policy

`BasicRiskEvaluator` maps each transaction to LOW, MEDIUM, or HIGH using:

- LOW: below the medium amount threshold and below the high-frequency threshold.
- MEDIUM: amount at or above the medium threshold but below the high threshold.
- HIGH: amount at or above the high threshold or bank frequency at or above the
  configured threshold inside the history window.
- Risk evaluation uses configurable transaction-amount thresholds and a configurable transaction-history window.
- Recent transaction frequency is evaluated within the configured history window supplied by RiskConfig.

## Testing

```bash
# Clean and run the complete test suite
mvn clean test

# Compile main and test sources without running tests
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
- Equal-priority routing rule ordering
- Provider failover scenarios
- Fallback-provider eligibility validation
- Provider selection independent of list order
- Unsupported-bank handling
- Routing audit trails and provider-check recording
- Risk evaluation
- Transaction-frequency analysis
- Risk configuration validation