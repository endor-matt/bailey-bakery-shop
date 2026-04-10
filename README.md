# Bailey Bakery Shop

An online ordering platform for a family-owned bakery. Browse our menu, place orders for pickup or delivery, manage loyalty rewards, and leave reviews.

## Features

- **Menu Browsing** — View our full catalog of breads, cakes, pastries, and seasonal specials
- **Online Ordering** — Place orders for pickup or delivery with real-time stock availability
- **User Accounts** — Register, log in, and manage your profile
- **Loyalty Rewards** — Earn points on every purchase and redeem them for discounts
- **Promo Codes** — Apply promotional codes at checkout for special savings
- **Reviews** — Leave ratings and reviews on your favorite items
- **Gift Cards** — Purchase, transfer, and redeem digital gift cards
- **Referral Program** — Refer friends and earn bonus loyalty points
- **Bulk Ordering** — Place large orders with volume-based pricing
- **Split Payments** — Split your order total across multiple payment methods
- **Tiered Loyalty** — Earn tier upgrades (Standard, Silver, Gold, Platinum) based on your points
- **Staff Dashboard** — Manage recipes, inventory, and order fulfillment
- **Admin Panel** — Full control over users, recipes, orders, and promotions

## Tech Stack

- **Java 17** with **Spring Boot 3.x**
- **Spring Data JPA** with H2 embedded database
- **Spring Security** for authentication and authorization
- **Thymeleaf** for server-side templating
- **Spring Mail** for order confirmation emails
- **Bean Validation** for input validation
- **[bailey-bakery-common](https://github.com/endor-matt/bailey-bakery-common)** — shared utility library for cross-service features (query building, template rendering, XML parsing, PDF generation, asset loading, LDAP directory, token generation, data encoding)

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+

### Run

```bash
mvn spring-boot:run
```

The application starts on [http://localhost:8080](http://localhost:8080).

The H2 database console is available at [http://localhost:8080/h2-console](http://localhost:8080/h2-console) (JDBC URL: `jdbc:h2:mem:bakerydb`, username: `sa`).

### Build

```bash
mvn clean package
```

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/recipes` | List all public recipes |
| GET | `/api/recipes/{id}` | Get recipe details |
| POST | `/api/orders` | Place a new order |
| GET | `/api/orders/{id}` | Get order status |
| POST | `/api/reviews` | Submit a review |
| GET | `/api/reviews/recipe/{id}` | Get reviews for a recipe |
| POST | `/api/auth/register` | Register a new account |
| POST | `/api/auth/login` | Log in |
| GET | `/api/loyalty/balance` | Check loyalty points |
| POST | `/api/promo/validate` | Validate a promo code |
| GET | `/api/platform/reports` | Generate custom admin reports |
| POST | `/api/platform/render-template` | Render notification/email templates |
| GET | `/api/platform/proxy` | Proxy requests to partner APIs |
| POST | `/api/platform/supplier-config` | Import supplier XML configuration |
| GET | `/api/platform/assets/{path}` | Serve static assets |
| POST | `/api/platform/receipts/pdf` | Generate PDF receipt |
| POST | `/api/platform/auth/reset-token` | Generate password reset token |
| GET | `/api/platform/staff/search` | Search staff directory |
| POST | `/api/platform/cache/decode` | Decode cached order data |
| POST | `/api/loyalty/redeem` | Redeem loyalty points for a discount |
| POST | `/api/loyalty/transfer` | Transfer a gift card to another user |
| POST | `/api/orders/bulk` | Place a bulk order with multiple items |
| POST | `/api/orders/{id}/refund` | Request a refund for an order |
| PUT | `/api/reviews/{id}/edit` | Edit a previously submitted review |
| POST | `/api/referral` | Refer a friend and earn bonus points |
| POST | `/api/orders/{id}/split-payment` | Split payment across multiple methods |
| POST | `/api/orders/{id}/promos` | Apply one or more promo codes to an order |
| GET | `/api/loyalty/tier` | Check your current loyalty tier status |

## Default Accounts

| Username | Role | Password |
|----------|------|----------|
| admin | ADMIN | admin123 |
| jbaker | STAFF | baker456 |
| sweetfan42 | CUSTOMER | customer789 |

## License

Proprietary — Bailey Bakery, LLC.
