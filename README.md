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
- **Provider routing** - Match bank-support and amount rules, then select an available provider.
- **Fallback routing** - Fall back from Provider A to Provider B when configured providers are unavailable.
- **Risk evaluation** - Classify transactions as low, medium, or high risk using amount and recent-frequency thresholds.
- **Input validation** - Reject missing products and invalid quantities.
- **Extensible architecture** - Checkout, routing, risk evaluation, and providers depend on interfaces or abstractions. New providers can be added by implementing PaymentProvider and updating routing configuration without changing the transaction or risk model.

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

- Product prices and order totals use `BigDecimal` to avoid floating-point money calculations.
- Order items validate that products are present and quantities are positive.
- The catalogue validates products and returns `Optional` for lookups that may not find a match.
- Receipt rendering returns a string; the application is responsible for printing it.
- Payment implementations share the `PaymentMethod` interface.
- Checkout depends on `PaymentMethod`, not concrete payment classes.
- To add a new payment rail, create a class that implements PaymentMethod and wire that implementation into PayNestApplication.
- Routing rules are sorted by priority.
- - RouteDecision records every evaluated rule and whether it matched, allowing routing outcomes to be reconstructed during reviews and testing.
- A supported bank is required before provider routing proceeds.
- A matching amount rule attempts Provider A first.
- Provider B is the fallback after Provider A is unavailable.
- Risk evaluation uses `RiskConfig` thresholds and `TransactionHistoryProvider`.
- New providers can be introduced by implementing the PaymentProvider contract and updating routing configuration. Existing transaction, risk, audit, and decision models remain unchanged.

### Smart routing policy

Rules are evaluated in ascending `priority()` order; lower numbers run first. The
routing policy is:

1. `BankSupportRule` determines whether the transaction bank is supported.
2. `AmountRoutingRule` determines whether the amount is at or below the configured
   routing threshold.
3. `FallbackRule` applies only when the bank is supported and no primary amount
   rule matched.

Provider selection is provider-ID based, not list-position based. A primary
amount match selects Provider A. If Provider A is unavailable, Provider B is
used as the fallback. If no amount rule matches, Provider B is the fallback for
a supported bank. Unsupported banks always return `NONE` and never set
`fallbackUsed=true`.

Example trace:

```text
[RouteDecision] provider=ProviderA rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] fallback=false reason=Primary policy matched: amount 500 is at or below the configured threshold; ProviderA selected.
```

If Provider A is unavailable for that supported FNB transaction:

```text
[RouteDecision] provider=ProviderB rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] fallback=true reason=ProviderA unavailable for the supported bank. Fallback ProviderB engaged.
```

### Risk policy

`BasicRiskEvaluator` maps each transaction to LOW, MEDIUM, or HIGH using:

- LOW: below the medium amount threshold and below the high-frequency threshold.
- MEDIUM: amount at or above the medium threshold but below the high threshold.
- HIGH: amount at or above the high threshold or bank frequency at or above the
  configured threshold inside the history window.
- Risk evaluation uses configurable transaction-amount thresholds and a configurable transaction-history window.
- Recent transaction frequency is evaluated within the configured history window supplied by RiskConfig.

## Routing behaviour

When routing is invoked, `DefaultRoutingEngine` evaluates the configured rules and returns a `RouteDecision`. The decision logger can print output such as:

```text
[RouteDecision] provider=ProviderA rules=[BankSupportRule=true, AmountRoutingRule=true, FallbackRule=false] fallback=false reason=Primary policy matched: amount 500 is at or below the configured threshold; ProviderA selected.

[RouteDecision] provider=ProviderB rules=[BankSupportRule=true, AmountRoutingRule=false, FallbackRule=true] fallback=true reason=No primary amount rule matched and ProviderA is not selected. Fallback ProviderB engaged.

[RouteDecision] provider=NONE rules=[BankSupportRule=false, AmountRoutingRule=true, FallbackRule=false] fallback=false reason=Bank 'UNSUPPORTED_BANK' is not supported by any provider.
```

### Example decisions

```text
Unsupported bank transaction
Amount: R500.00
Bank: UNSUPPORTED_BANK
Applied rules:
- BankSupportRule=false
- AmountRoutingRule=true
- FallbackRule=false
Provider selected: NONE
Fallback used: false
Reason: Bank 'UNSUPPORTED_BANK' is not supported by any provider.

Supported low-amount transaction
Amount: R500.00
Bank: FNB
Applied rules:
- BankSupportRule=true
- AmountRoutingRule=true
- FallbackRule=false
Provider selected: ProviderA
Fallback used: false

Supported transaction using fallback
Amount: R10 000.00
Bank: FNB
Applied rules:
- BankSupportRule=true
- AmountRoutingRule=false
- FallbackRule=true
Provider selected: ProviderB
Fallback used: true
Reason: No primary amount rule matched and ProviderA is not selected. Fallback ProviderB engaged.
```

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
- Bank-support rules
- Amount-routing rules
- Routing priority ordering
- Provider failover scenarios
- Provider selection independent of list order
- Unsupported-bank handling
- Risk evaluation
- Transaction-frequency analysis
- Provider and risk configuration validation