# Bailey Bakery Shop

An online ordering platform for a family-owned bakery. Browse our menu, place orders for pickup or delivery, manage loyalty rewards, and leave reviews.

## Features

- **Menu Browsing** — View our full catalog of breads, cakes, and pastries with descriptions and pricing
- **Online Ordering** — Place orders with real-time stock tracking and order status updates
- **User Accounts** — Register, log in, and manage your profile
- **Loyalty Rewards** — Earn points on every purchase and redeem them for discounts
- **Reviews** — Share your experience and read what others think about our baked goods
- **Promo Codes** — Apply discount codes at checkout
- **Staff Dashboard** — Manage recipes, view orders, and update inventory
- **Admin Panel** — Full control over users, orders, and bakery settings

## Tech Stack

- **Java 17** with **Spring Boot 3.1**
- **Spring Data JPA** with H2 embedded database
- **Spring Security** for authentication and authorization
- **Thymeleaf** for server-side templates
- **Spring Mail** for order confirmations and notifications
- **Bean Validation** for input validation

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+

### Run the Application

```bash
mvn spring-boot:run
```

The application starts on [http://localhost:8080](http://localhost:8080).

### H2 Database Console

Available at [http://localhost:8080/h2-console](http://localhost:8080/h2-console) during development.

- **JDBC URL:** `jdbc:h2:mem:bakerydb`
- **Username:** `sa`

### Build

```bash
mvn clean package
```

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/recipes` | List all available recipes |
| GET | `/api/recipes/{id}` | Get recipe details |
| POST | `/api/orders` | Place a new order |
| GET | `/api/orders/{id}` | Check order status |
| POST | `/api/reviews` | Submit a review |
| GET | `/api/reviews/{recipeId}` | Get reviews for a recipe |
| POST | `/api/auth/register` | Create a new account |
| POST | `/api/auth/login` | Log in |
| GET | `/api/loyalty/{userId}` | Check loyalty points |
| POST | `/api/promo/validate` | Validate a promo code |

## Default Accounts

| Username | Role | Password |
|----------|------|----------|
| bailey_admin | Admin | admin123 |
| baker_jane | Staff | baker456 |
| john_doe | Customer | customer789 |

## Project Structure

```
src/main/java/com/baileybakery/
  ├── BaileyBakeryApplication.java
  ├── config/          # Security and app configuration
  ├── controller/      # REST and web controllers
  ├── model/           # JPA entity classes
  ├── repository/      # Spring Data repositories
  └── service/         # Business logic
```

## License

Copyright 2024 Bailey Family Bakery. All rights reserved.
