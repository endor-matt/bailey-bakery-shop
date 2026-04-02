# Phase 0: Scaffold

## Task
Create the project skeleton that all subsequent phases build on. This must compile with `mvn compile` when done.

## What To Create

### 1. `pom.xml`
- Java 17, Spring Boot 3.x (use a specific older minor version like 3.1.5 to maximize transitive CVEs)
- Spring Boot starters: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `spring-boot-starter-thymeleaf`, `spring-boot-starter-mail`, `spring-boot-starter-validation`
- H2 database (embedded)
- **Do NOT add the vulnerable SCA dependencies yet** — those come in Phase 1
- Group ID: `com.baileybakery`, Artifact ID: `bailey-bakery`

### 2. `src/main/java/com/baileybakery/BaileyBakeryApplication.java`
Standard Spring Boot main class.

### 3. Model / Entity Classes (all in `com.baileybakery.model`)

**`Recipe.java`** — JPA entity:
- `id` (Long, auto-generated)
- `name` (String)
- `description` (String)
- `ingredients` (String — stored as text, the "secret recipe" content)
- `instructions` (String)
- `category` (String — e.g., "cakes", "bread", "pastries")
- `price` (double)
- `stockQuantity` (int)
- `createdBy` (String — username of the staff who created it)
- `isPublic` (boolean — whether customers can see the full recipe)

**`User.java`** — JPA entity:
- `id` (Long, auto-generated)
- `username` (String)
- `email` (String)
- `password` (String — stored hashed, but we'll add weak hashing later)
- `fullName` (String)
- `role` (String — defaults to "CUSTOMER", can be "STAFF" or "ADMIN")
- `isAdmin` (boolean — defaults to false)
- `loyaltyPoints` (int — defaults to 0)

**`Order.java`** — JPA entity:
- `id` (Long, auto-generated)
- `userId` (Long)
- `recipeId` (Long)
- `quantity` (int)
- `total` (double)
- `status` (String — "PENDING", "CONFIRMED", "DELIVERED", "CANCELLED")
- `orderDate` (LocalDateTime)
- `customerName` (String)

**`Review.java`** — JPA entity:
- `id` (Long, auto-generated)
- `userId` (Long)
- `recipeId` (Long)
- `content` (String — this is where stored XSS lives)
- `rating` (int)
- `createdAt` (LocalDateTime)

**`LoyaltyAccount.java`** — JPA entity:
- `id` (Long, auto-generated)
- `userId` (Long)
- `points` (int)

**`PromoCode.java`** — JPA entity:
- `id` (Long, auto-generated)
- `code` (String)
- `discountPercent` (double)
- `usesRemaining` (int)

### 4. Repository Interfaces (all in `com.baileybakery.repository`)
Create Spring Data JPA repositories for each entity: `RecipeRepository`, `UserRepository`, `OrderRepository`, `ReviewRepository`, `LoyaltyAccountRepository`, `PromoCodeRepository`.

Add custom finder methods:
- `UserRepository`: `findByUsername(String username)`, `findByEmail(String email)`
- `RecipeRepository`: `findByCategory(String category)`, `findByCreatedBy(String username)`
- `PromoCodeRepository`: `findByCode(String code)`

### 5. `src/main/resources/application.properties`
```properties
spring.application.name=bailey-bakery
server.port=8080
spring.datasource.url=jdbc:h2:mem:bakerydb
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=bakery_orders_db_2024
spring.jpa.hibernate.ddl-auto=create-drop
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
jwt.secret=myJwtSecretKeyThatShouldNotBeHardcoded123456
cloud.aws.credentials.access-key=AKIAIOSFODNN7EXAMPLE
cloud.aws.credentials.secret-key=wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY
stripe.api.key=sk_live_51ABC123DEFghiJKLmnoPQR456stuVWX789yzABC012
spring.mail.password=bakery_smtp_pass_2024
```

### 6. `src/main/resources/data.sql`
Seed data — insert 5-10 recipes, 3 users (admin, staff, customer), a few orders, and 2 promo codes. Use realistic bakery data.

### 7. `README.md`
Write this as if it's a real project:
> **Bailey Bakery Shop** — An online ordering platform for a family-owned bakery. Browse our menu, place orders for pickup or delivery, manage loyalty rewards, and leave reviews. Built with Spring Boot.

Include: features list, tech stack, how to run (`mvn spring-boot:run`), API endpoints overview. **No mention of intentional vulnerabilities.**

## Verify
```bash
mvn compile
mvn spring-boot:run  # Should start on port 8080 with H2 console at /h2-console
```
