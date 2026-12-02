# PayNest

A lightweight Java-based commerce and payment simulation system for small businesses in South Africa.

PayNest is an early-stage South African fintech project exploring accessible commerce tools for small merchants. Built with Java, the application demonstrates core e-commerce functionality, including product catalogue management, customer orders, receipt generation, and simulated payment processing.

The project focuses on clean object-oriented design, reliable monetary calculations, and extensible payment processing through interchangeable payment methods.

## Features

- Product Catalogue Management – Maintain an in-memory product catalogue with lookups by product ID or product name.
- Order Management – Create customer orders and add products with validated quantities.
- Accurate Monetary Calculations – Use Java's BigDecimal to calculate item prices and order totals without floating-point precision errors.
- Receipt Generation – Generate formatted receipts with South African Rand (ZAR) currency formatting.
- Flexible Payment Processing – Support interchangeable simulated payment methods:
  - Card
  - Electronic Funds Transfer (EFT)
  - PayPal
  - Digital Wallet
- Payment Provider Routing – Route supported bank transactions to simulated providers using configurable bank support and amount rules, with fallback handling.
- Risk Evaluation – Classify transactions as low, medium, or high risk based on configured amount and recent transaction-frequency thresholds.
- Input Validation – Validate products and order quantities to help maintain data consistency.
- Extensible Architecture – Use interfaces and service classes to separate business logic and simplify future enhancements.

Important: Payment processing, provider routing, and risk evaluation are simulations. The application does not connect to external payment providers, process actual transactions, or transfer money.

## Requirements

- JDK 21
- Maven 3.9 or later

## Getting Started

```bash
# Clone the repository

git clone https://github.com/Umuzi-skillslab/merchant-order-desk-and-catalogue-engine-odirilemotshwaedi.git

# Compile the application

mvn compile

# Start the application

mvn exec:java
```

The sample application creates a catalogue, builds an order for a customer, prints its receipt, and checks out using the simulated PayPal implementation. Routing and risk evaluation are separate simulation modules and are not invoked by this entry point.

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
│   │   ├── app/          # Application entry point
│   │   ├── config/       # Routing configuration
│   │   ├── domain/       # Customers, orders, products, and transactions
│   │   ├── helperMethod/ # Shared helpers such as currency formatting
│   │   ├── payment/      # Checkout payment methods
│   │   ├── providers/    # Simulated payment providers
│   │   ├── risk/         # Transaction risk evaluation
│   │   ├── routing/      # Routing engine and route decisions
│   │   ├── rules/        # Bank support, amount, and fallback rules
│   │   └── service/      # Catalogue, order, and receipt services
│   └── test/java/com/paynest/
│       ├── providers/
│       ├── risk/
│       ├── routing/
│       ├── payment/
│       └── service/
├── pom.xml
└── README.md
```

## Design notes

- Product prices and order totals use BigDecimal to avoid floating-point money calculations.
- Order items validate that products are present and quantities are positive.
- The catalogue validates products and returns Optional for lookups that may not find a match.
- Receipt rendering returns a string; the application is responsible for printing it.
- Payment implementations share the PaymentMethod interface. This allows checkout to work with any payment rail through polymorphism rather than relying on a large method containing conditional logic for every payment type.
- Checkout depends on the PaymentMethod abstraction rather than concrete payment classes, reducing coupling and making the payment flow easier to maintain.
- New payment methods can be added without changing checkout logic because checkout depends on the PaymentMethod interface.
- To add a new payment rail, create a class that implements PaymentMethod and wire that implementation into PayNestApplication.
- Routing rules are evaluated in priority order. A matching bank-support rule is required; a matching amount rule selects Provider A when available, while Provider B is used as fallback if Provider A is unavailable or no amount rule matches.
- Risk evaluation uses `RiskConfig` thresholds and a `TransactionHistoryProvider`; it is separate from the sample checkout flow.

## Audit example
When routing is invoked, the decision logger produces output like:

```text
[RouteDecision] provider=ProviderA rules=[BankSupportRule, AmountRoutingRule] fallback=false reason=ProviderA selected because the transaction matched the configured amount-routing rule.

[RouteDecision] provider=ProviderB rules=[BankSupportRule] fallback=true reason=No primary routing rule qualified. Fallback ProviderB engaged.

[RouteDecision] provider=NONE rules=[] fallback=false reason=Bank 'UNSUPPORTED_BANK' is not supported by any provider.
```

## Example routing decisions
```text
Unsupported bank transaction
Amount: R500.00 
Bank: UNSUPPORTED_BANK
Applied rules: none
Provider selected: NONE 
Fallback used: false
Reason: Bank 'UNSUPPORTED_BANK' is not supported by any provider.

Supported low-amount transaction
Amount: R500.00
Bank: FNB
Applied rules: 
- BankSupportRule
- AmountRoutingRule
Provider selected: ProviderA
Fallback used: false

Supported transaction using fallback
Amount: R10 000.00
Bank: FNB
Applied rules: 
- BankSupportRule
Provider selected: ProviderB
Fallback used: true
Reason:
No primary routing rule qualified. Fallback ProviderB engaged.
```

## Testing
PayNest includes automated tests for order validation, receipt generation, payment-method behavior, simulated providers, transaction risk evaluation, and routing scenarios such as supported and unsupported banks and fallback routing.

```bash
# Run the complete test suite using:
mvn test
```