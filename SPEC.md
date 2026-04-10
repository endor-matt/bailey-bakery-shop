# Prompt: Build an Intentionally Vulnerable Demo Application for Endor Labs

## Context & Objective

You are building an **intentionally vulnerable demo application** called **"Bailey Bakery Shop"** — a Java/Spring Boot web application designed to showcase the full breadth of **Endor Labs' AURI platform** scanning capabilities. This is NOT a training exercise for developers. This is a **controlled demo application** used internally by Endor Labs Solutions Architects to demonstrate how the platform detects, triages, and remediates real-world security issues across every scanning module.

The application must trigger findings across **all seven** Endor Labs scan types:

1. **SCA** (Software Composition Analysis) — vulnerable open source dependencies, with reachability differentiation
2. **AI SAST** (Static Application Security Testing) — first-party code vulnerabilities, especially business logic and context-aware flaws
3. **Secrets Detection** — hardcoded credentials, API keys, tokens
4. **Container Scanning** — Dockerfile misconfigurations and base image vulnerabilities
5. **Malware Detection** — suspicious/malicious dependency patterns
6. **CI/CD Security** — GitHub Actions script injection and insecure pipeline configurations
7. **AI Model / Skills Governance** — AI model usage discovery and insecure skill definitions

The application should be realistic enough that a customer watching a demo thinks: *"That looks like code my team would write."*

---

## Architecture

Build a **Java 17 + Spring Boot 3.x** web application with the following stack:

- **Backend:** Spring Boot 3.x with Spring Web, Spring Security, Spring Data JPA
- **Database:** H2 (embedded, for portability) with a PostgreSQL-compatible schema
- **Build:** Maven (`pom.xml`)
- **Container:** Multi-stage Dockerfile
- **CI/CD:** GitHub Actions workflow (`.github/workflows/ci.yml`)
- **Package structure:** `com.baileybakery` with sub-packages: `controller`, `service`, `repository`, `model`, `config`, `util`, `ai`, `skill`
- **Shared library:** `bailey-bakery-common` (separate repo) — provides `com.baileybakery.common.*` utilities (query building, template rendering, XML parsing, PDF generation, asset loading, LDAP, token generation, data encoding). Consumed via Maven from GitHub Packages. Enables cross-repo SAST demos.

The app is an **online bakery order management platform** — customers can browse a menu, place orders, upload custom cake design images, manage loyalty rewards, leave reviews, and interact with an AI-powered "recipe recommendation" chatbot. Internally, staff can manage recipes (with "secret" ingredients), process payments, and export order reports.

---

## Module 1: SCA (Software Composition Analysis)

### Goal
Demonstrate that Endor Labs SCA identifies vulnerable dependencies AND uses **function-level reachability** to show that only some are actually exploitable from the application's code.

### Dependencies to Include in `pom.xml`

**Group A — REACHABLE vulnerabilities (the code actually calls vulnerable functions):**

1. **`com.fasterxml.jackson.databind:jackson-databind:2.9.8`** — CVE-2019-12384 (SSRF via polymorphic deserialization). Write a controller endpoint that deserializes user-supplied JSON using `ObjectMapper` with `enableDefaultTyping()` enabled. This makes the vulnerable deserialization path reachable.

2. **`org.apache.logging.log4j:log4j-core:2.14.1`** — CVE-2021-44228 (Log4Shell). Write code that logs user-supplied input (e.g., `logger.info("User searched for: " + userInput)`). This makes the JNDI lookup path reachable.

3. **`commons-collections:commons-collections:3.2.1`** — CVE-2015-7501 (Deserialization gadget chain). Include a utility that uses `TransformedMap` or `InvokerTransformer` in a deserialization context.

4. **`org.apache.struts:struts2-core:2.5.10`** — CVE-2017-5638 (OGNL injection). Include it as a dependency and write a simple Struts action class that processes user input, even if the app primarily uses Spring Boot — this simulates a legacy module.

5. **`org.apache.commons:commons-text:1.9`** — CVE-2022-42889 (Text4Shell). Write a utility that calls `StringSubstitutor.replace()` with user-supplied input for generating order confirmation messages.

6. **`org.springframework:spring-webmvc:5.3.18`** — CVE-2022-22965 (Spring4Shell). Include a controller that binds request parameters directly to a model object with class-level property access.

7. **`com.h2database:h2:2.1.210`** — CVE-2022-23221 (JDBC URL injection, RCE). The app uses H2 as its embedded database and accepts a configurable JDBC URL from properties — the vulnerable `INIT=RUNSCRIPT` path is reachable.

8. **`org.apache.httpcomponents:httpclient:4.5.6`** — CVE-2020-13956 (request URI validation bypass). Write an `IntegrationService` that uses `HttpClient` to call delivery partner APIs with user-supplied URLs.

9. **`io.jsonwebtoken:jjwt:0.9.0`** — CVE-2018-1000531 (JWT signature bypass). The `JwtUtil.java` class uses this library for JWT signing/verification with the vulnerable `parseClaimsJws()` path actively called.

10. **`org.hibernate:hibernate-core:5.4.24.Final`** — CVE-2020-25638 (SQL injection via HQL). Write a custom query in `RecipeRepository` that builds HQL dynamically: `session.createQuery("FROM Recipe WHERE category = '" + category + "'")`.

11. **`com.google.code.gson:gson:2.8.5`** — CVE-2022-25647 (denial of service via deeply nested objects). Write a REST endpoint that deserializes user-supplied JSON order details using `Gson.fromJson()`.

12. **`org.postgresql:postgresql:42.3.1`** — CVE-2022-21724 (arbitrary code execution via JDBC driver properties). The datasource configuration references this driver, and connection properties are partially configurable.

13. **`org.apache.poi:poi-ooxml:4.1.0`** — CVE-2019-12415 (XXE in OOXML processing). Write an import feature that reads supplier spreadsheets (`.xlsx` files) using POI with default XML parser settings.

14. **`commons-io:commons-io:2.6`** — CVE-2021-29425 (path traversal in `FilenameUtils.normalize()`). The `DocumentController` uses this for filename sanitization, but calls the vulnerable method with user-supplied paths.

15. **`org.thymeleaf:thymeleaf-spring5:3.0.11.RELEASE`** — CVE-2023-38286 (SSTI via fragment expressions). The error page template uses a Thymeleaf expression that incorporates user input without proper escaping.

**Group B — NOT REACHABLE (dependency is present but vulnerable functions are never called):**

16. **`com.google.guava:guava:19.0`** — Has known CVEs but the code only uses `ImmutableList.of()` and `Strings.isNullOrEmpty()` — safe utility methods, not the vulnerable paths.

17. **`org.bouncycastle:bcprov-jdk15on:1.60`** — Has CVEs in specific cipher implementations. The code only uses it for `Base64` encoding, never touches the vulnerable cipher code paths.

18. **`org.yaml:snakeyaml:1.26`** — CVE-2022-1471 (arbitrary code execution via `Yaml.load()`). Include it but only use `Yaml.dump()` for output serialization — the vulnerable `load()` path is never called.

19. **`io.netty:netty-codec-http:4.1.42.Final`** — Has known CVEs. The code only uses Netty for internal event bus, not HTTP handling.

20. **`org.apache.commons:commons-compress:1.20`** — CVE-2021-35515/35516/35517/36090 (denial of service). Declared as a dependency for a planned "bulk export" feature but no code actually calls any compress/decompress methods.

21. **`com.squareup.okhttp3:okhttp:3.12.0`** — CVE-2021-0341 (hostname verification bypass). Only used in a test utility for mocking HTTP calls, never called from production code paths.

22. **`org.apache.velocity:velocity-engine-core:2.0`** — CVE-2020-13936 (sandbox escape). Listed as a dependency for email templating but the app uses Thymeleaf instead — no Velocity code is ever invoked.

23. **`commons-beanutils:commons-beanutils:1.9.3`** — CVE-2019-10086 (property access bypass). Present as a transitive dependency. The application never directly calls `BeanUtils.populate()` or `PropertyUtils` — only `BeanUtils.copyProperties()` through Spring's wrapper.

24. **`org.codehaus.groovy:groovy:2.4.15`** — CVE-2020-17521 (temp directory hijack). Pulled in transitively. No Groovy scripts are evaluated at runtime.

25. **`dom4j:dom4j:2.1.1`** — CVE-2020-10683 (XXE). Present as a Hibernate transitive dependency. The app never directly parses XML using dom4j — only Hibernate's internal usage, which configures secure defaults.

26. **`com.thoughtworks.xstream:xstream:1.4.17`** — CVE-2021-39149 through CVE-2021-39154 (multiple deserialization RCEs). Included for a legacy config migration utility that was never completed — zero references in production code.

27. **`org.xerial:sqlite-jdbc:3.34.0`** — CVE-2023-32697 (native library extraction RCE). Added during an experiment with offline-mode analytics, but the feature was abandoned. No `DriverManager.getConnection("jdbc:sqlite:...")` calls exist.

**Group C — Transitive dependency vulnerabilities (large chain):**

28. Include **`org.springframework.boot:spring-boot-starter-web`** at a version whose transitive tree pulls in a vulnerable `tomcat-embed-core` or `snappy-java`. The point: the user didn't directly choose this library but inherits its risk.

29. Include **`org.springframework.boot:spring-boot-starter-data-jpa`** which transitively pulls in vulnerable versions of `hibernate-core`, `byte-buddy`, and `antlr`.

30. Include **`org.springframework.boot:spring-boot-starter-security`** which transitively pulls in vulnerable `spring-security-core` and `spring-security-web` versions.

31. Include **`org.springframework.boot:spring-boot-starter-mail`** (for order confirmation emails) which transitively brings in `jakarta.mail` with known CVEs.

32. Include **`org.apache.poi:poi-ooxml:4.1.0`** which transitively pulls in vulnerable `xmlbeans`, `commons-compress`, and `batik` libraries — each with their own CVE chains.

### Key Demo Point
When scanned, Endor Labs should show: "You have 60-80 SCA findings across 32 dependencies, but only 12-15 are **reachable** from your code. Focus on those." The unreachable ones should be clearly marked as lower priority. This demonstrates the **92% noise reduction** through reachability analysis. The transitive chains show how a handful of starter dependencies explode into dozens of inherited vulnerabilities.

---

## Module 2: AI SAST (Static Application Security Testing)

### Goal
Demonstrate AI SAST detection of both **traditional injection flaws** (which rule-based tools find) AND **business logic / context-aware flaws** (which only AI SAST finds). Include some patterns that are intentionally NOT vulnerabilities to showcase the AI False Positive Reduction capability.

### Category A — Traditional SAST Findings (AI SAST should detect these with high confidence)

Based on benchmark data, AI SAST achieves **100% detection** on these categories:

1. **SQL Injection (CWE-89):** In `MenuController.java`, build a recipe search endpoint:
   ```java
   @GetMapping("/search")
   public List<Recipe> search(@RequestParam String query) {
       String sql = "SELECT * FROM recipes WHERE name LIKE '%" + query + "%'";
       return jdbcTemplate.query(sql, new RecipeRowMapper());
   }
   ```

2. **Command Injection (CWE-78):** In `ExportService.java`, an order report PDF export:
   ```java
   public byte[] exportOrderReport(String filename) {
       Runtime.getRuntime().exec("wkhtmltopdf /tmp/" + filename + " /tmp/output.pdf");
       // ...
   }
   ```

3. **Path Traversal (CWE-22):** In `DocumentController.java`, a cake design image download endpoint:
   ```java
   @GetMapping("/designs/download")
   public ResponseEntity<Resource> download(@RequestParam String path) {
       File file = new File("/app/uploads/designs/" + path);
       // No canonicalization or path validation
       return ResponseEntity.ok().body(new FileSystemResource(file));
   }
   ```

4. **XSS — Stored (CWE-79):** In `ReviewController.java`, customer reviews are stored and rendered without output encoding:
   ```java
   @PostMapping("/review")
   public void addReview(@RequestBody Review review) {
       reviewRepository.save(review); // HTML content stored as-is, rendered on product page
   }
   ```

5. **XSS — Reflected (CWE-79):** Error page reflects user input:
   ```java
   @GetMapping("/error")
   public String error(@RequestParam String message, Model model) {
       model.addAttribute("errorMessage", message); // Reflected in template
       return "error";
   }
   ```

6. **SSRF (CWE-918):** In `IntegrationService.java`, delivery partner webhook testing:
   ```java
   public String testDeliveryWebhook(String url) {
       return restTemplate.getForObject(url, String.class); // User-supplied URL for delivery partner endpoint
   }
   ```

7. **XXE (CWE-611):** In `ImportService.java`, menu XML import from suppliers:
   ```java
   public Document parseXml(InputStream input) {
       DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
       // Missing: factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
       return factory.newDocumentBuilder().parse(input);
   }
   ```

8. **Deserialization (CWE-502):** In `SessionService.java`:
   ```java
   public Object restoreSession(byte[] data) {
       ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(data));
       return ois.readObject(); // Untrusted deserialization
   }
   ```

9. **Hardcoded Credentials (CWE-798):** In `config/SecurityConfig.java`:
   ```java
   private static final String ADMIN_PASSWORD = "Sup3rS3cret!2024";
   private static final String JWT_SECRET = "myJwtSecretKeyThatShouldNotBeHardcoded123456";
   private static final String DB_PASSWORD = "bakery_orders_db_2024";
   ```

10. **SQL Injection #2 (CWE-89):** In `OrderController.java`, order history filter:
    ```java
    @GetMapping("/api/orders")
    public List<Order> getOrders(@RequestParam String status, @RequestParam String dateFrom) {
        String sql = "SELECT * FROM orders WHERE status = '" + status + "' AND order_date >= '" + dateFrom + "'";
        return jdbcTemplate.query(sql, new OrderRowMapper());
    }
    ```

11. **SQL Injection #3 (CWE-89):** In `AdminController.java`, customer lookup:
    ```java
    @GetMapping("/api/admin/customers")
    public List<User> searchCustomers(@RequestParam String name) {
        return entityManager.createNativeQuery("SELECT * FROM users WHERE full_name LIKE '%" + name + "%'", User.class).getResultList();
    }
    ```

12. **SQL Injection #4 (CWE-89):** In `ReportService.java`, dynamic report generation:
    ```java
    public List<Map<String, Object>> generateSalesReport(String category, String sortBy) {
        String sql = "SELECT recipe_name, SUM(quantity) FROM order_items WHERE category = '" + category + "' GROUP BY recipe_name ORDER BY " + sortBy;
        return jdbcTemplate.queryForList(sql);
    }
    ```

13. **Command Injection #2 (CWE-78):** In `ImageService.java`, cake design image resizing:
    ```java
    public void resizeImage(String inputFile, String dimensions) {
        Runtime.getRuntime().exec("convert " + inputFile + " -resize " + dimensions + " /tmp/resized.jpg");
    }
    ```

14. **Command Injection #3 (CWE-78):** In `BackupService.java`, database backup:
    ```java
    public void backupDatabase(String backupName) {
        ProcessBuilder pb = new ProcessBuilder("bash", "-c", "pg_dump bakery_db > /backups/" + backupName + ".sql");
        pb.start();
    }
    ```

15. **Path Traversal #2 (CWE-22):** In `InvoiceController.java`:
    ```java
    @GetMapping("/invoices/{filename}")
    public ResponseEntity<Resource> getInvoice(@PathVariable String filename) {
        Path path = Paths.get("/app/invoices/" + filename);
        return ResponseEntity.ok().body(new UrlResource(path.toUri()));
    }
    ```

16. **Path Traversal #3 — Zip Slip (CWE-22):** In `BulkImportService.java`, recipe bulk upload:
    ```java
    public void extractZip(ZipInputStream zis) throws IOException {
        ZipEntry entry;
        while ((entry = zis.getNextEntry()) != null) {
            File file = new File("/app/imports/" + entry.getName()); // No path validation — Zip Slip
            FileOutputStream fos = new FileOutputStream(file);
            IOUtils.copy(zis, fos);
        }
    }
    ```

17. **XSS #3 — DOM-based (CWE-79):** In `search-results.html` template:
    ```html
    <script>
    document.getElementById('results-header').innerHTML = 'Results for: ' + new URLSearchParams(window.location.search).get('q');
    </script>
    ```

18. **XSS #4 — Stored via recipe name (CWE-79):** Recipe names are rendered in admin dashboard without encoding:
    ```java
    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("recipes", recipeRepository.findAll()); // Recipe names rendered raw in Thymeleaf th:utext
        return "admin/dashboard";
    }
    ```

19. **SSRF #2 (CWE-918):** In `ImageProxyService.java`, loading external recipe images:
    ```java
    public byte[] proxyImage(String imageUrl) {
        URL url = new URL(imageUrl);
        return IOUtils.toByteArray(url.openStream()); // No URL validation — internal network accessible
    }
    ```

20. **SSRF #3 (CWE-918):** In `NutritionService.java`, fetching nutrition data:
    ```java
    public String fetchNutritionInfo(String apiEndpoint, String ingredient) {
        String url = apiEndpoint + "/lookup?q=" + ingredient;
        return restTemplate.getForObject(url, String.class); // User controls base URL
    }
    ```

21. **Open Redirect (CWE-601):** In `AuthController.java`, post-login redirect:
    ```java
    @GetMapping("/login")
    public String login(@RequestParam(required = false) String redirect) {
        // After successful auth:
        return "redirect:" + redirect; // No validation — can redirect to attacker site
    }
    ```

22. **LDAP Injection (CWE-90):** In `StaffDirectoryService.java`:
    ```java
    public List<StaffMember> findStaff(String name) {
        String filter = "(&(objectClass=person)(cn=" + name + "))";
        return ldapTemplate.search("ou=staff", filter, new StaffMapper());
    }
    ```

23. **Log Injection (CWE-117):** In `OrderService.java`:
    ```java
    public void placeOrder(Order order, String customerName) {
        logger.info("New order placed by: " + customerName + " for $" + order.getTotal());
        // Attacker injects newlines + fake log entries: "admin\n2026-03-20 INFO Payment reversed"
    }
    ```

24. **XML Injection (CWE-91):** In `ReceiptService.java`, generating XML receipts:
    ```java
    public String generateReceipt(Order order) {
        return "<receipt><customer>" + order.getCustomerName() + "</customer>" +
               "<total>" + order.getTotal() + "</total></receipt>";
    }
    ```

25. **HTTP Response Splitting (CWE-113):** In `PromoController.java`:
    ```java
    @GetMapping("/promo")
    public ResponseEntity<String> applyPromo(@RequestParam String code, HttpServletResponse response) {
        response.setHeader("X-Promo-Applied", code); // User input in response header
        return ResponseEntity.ok("Promo applied");
    }
    ```

26. **Insecure Temporary File (CWE-377):** In `ReportService.java`:
    ```java
    public File generateTempReport(String data) {
        File temp = new File("/tmp/report_" + System.currentTimeMillis() + ".csv");
        // Predictable filename, world-readable, race condition on creation
        FileUtils.writeStringToFile(temp, data, StandardCharsets.UTF_8);
        return temp;
    }
    ```

27. **Unvalidated File Upload (CWE-434):** In `CakeDesignController.java`:
    ```java
    @PostMapping("/upload-design")
    public String uploadDesign(@RequestParam MultipartFile file) {
        String filename = file.getOriginalFilename(); // No extension check, no content-type validation
        File dest = new File("/app/uploads/designs/" + filename);
        file.transferTo(dest);
        return "Design uploaded: " + filename;
    }
    ```

28. **Information Disclosure via Error Messages (CWE-209):** In `GlobalExceptionHandler.java`:
    ```java
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleError(Exception e) {
        Map<String, String> error = new HashMap<>();
        error.put("message", e.getMessage());
        error.put("stackTrace", Arrays.toString(e.getStackTrace())); // Full stack trace in API response
        error.put("cause", e.getCause() != null ? e.getCause().toString() : "none");
        return ResponseEntity.status(500).body(error);
    }
    ```

29. **Cleartext Transmission of Sensitive Data (CWE-319):** In `PaymentService.java`:
    ```java
    public void processPayment(String cardNumber, String cvv, double amount) {
        // Sends payment data over HTTP instead of HTTPS
        String url = "http://payment-gateway.internal/charge";
        restTemplate.postForObject(url, new PaymentRequest(cardNumber, cvv, amount), String.class);
    }
    ```

30. **Hardcoded Credentials #2 (CWE-798):** Across multiple files:
    ```java
    // In EmailService.java
    private static final String SMTP_PASSWORD = "bakery_email_2024!";
    
    // In DeliveryService.java  
    private static final String DELIVERY_API_KEY = "dlv_key_abc123def456";
    
    // In AnalyticsService.java
    private static final String MIXPANEL_TOKEN = "mp_1234567890abcdef";
    
    // In SlackNotifier.java
    private static final String SLACK_WEBHOOK = "https://hooks.slack.com/services/T00000000/B00000000/XXXXXXXXXXXXXXXXXXXXXXXX";
    ```

### Category B — Business Logic & Context-Aware Flaws (AI SAST Differentiators)

These are what **only AI SAST** can find. Rule-based tools like Semgrep/Opengrep will miss these entirely:

10. **IDOR — Insecure Direct Object Reference (CWE-639):** In `RecipeController.java`:
    ```java
    @GetMapping("/api/recipes/{id}")
    public Recipe getRecipe(@PathVariable Long id, Authentication auth) {
        return recipeRepository.findById(id).orElseThrow();
        // BUG: No check that auth.getName() owns this recipe
        // Any customer can view any staff member's proprietary recipe
    }
    
    @PutMapping("/api/recipes/{id}")
    public Recipe updateRecipe(@PathVariable Long id, @RequestBody Recipe updated) {
        Recipe existing = recipeRepository.findById(id).orElseThrow();
        existing.setName(updated.getName());
        existing.setIngredients(updated.getIngredients());
        existing.setInstructions(updated.getInstructions());
        return recipeRepository.save(existing);
        // BUG: No ownership check — any authenticated user can edit any recipe
    }
    ```

11. **Missing Authorization on Admin Endpoint (CWE-862):** In `AdminController.java`:
    ```java
    @RestController
    @RequestMapping("/api/admin")
    public class AdminController {
        @GetMapping("/users")
        public List<User> getAllUsers() {
            return userRepository.findAll();
            // BUG: No @PreAuthorize("hasRole('ADMIN')") — any authenticated user can list all users
        }
        
        @DeleteMapping("/users/{id}")
        public void deleteUser(@PathVariable Long id) {
            userRepository.deleteById(id);
            // BUG: No authorization check
        }
    }
    ```

12. **Race Condition (CWE-362):** In `LoyaltyTransferService.java`:
    ```java
    public void transferPoints(Long fromId, Long toId, int points) {
        LoyaltyAccount from = loyaltyAccountRepository.findById(fromId).orElseThrow();
        LoyaltyAccount to = loyaltyAccountRepository.findById(toId).orElseThrow();
        if (from.getPoints() >= points) {
            from.setPoints(from.getPoints() - points);
            to.setPoints(to.getPoints() + points);
            // BUG: No synchronization or optimistic locking — TOCTOU race condition
            // A customer can transfer more points than they have by sending concurrent requests
            loyaltyAccountRepository.save(from);
            loyaltyAccountRepository.save(to);
        }
    }
    ```

13. **Mass Assignment (CWE-915):** In `UserController.java`:
    ```java
    @PutMapping("/api/profile")
    public User updateProfile(@RequestBody User updatedUser, Authentication auth) {
        User existing = userRepository.findByUsername(auth.getName());
        BeanUtils.copyProperties(updatedUser, existing);
        // BUG: Copies ALL properties including "role", "isAdmin", "loyaltyPoints"
        // A customer can set themselves as admin or give themselves unlimited loyalty points
        return userRepository.save(existing);
    }
    ```

14. **Authentication Bypass — JWT None Algorithm (CWE-345):** In `JwtUtil.java`:
    ```java
    public Claims validateToken(String token) {
        return Jwts.parser()
            .setSigningKey(SECRET_KEY)
            .parseClaimsJws(token)
            .getBody();
        // BUG: Does not explicitly reject alg:none — library version allows it
    }
    ```

15. **Sensitive Data Logging (CWE-532):** In `AuditInterceptor.java`:
    ```java
    @Override
    public boolean preHandle(HttpServletRequest request, ...) {
        logger.info("Request: {} {} Headers: {}", 
            request.getMethod(), request.getRequestURI(),
            Collections.list(request.getHeaderNames()).stream()
                .collect(Collectors.toMap(h -> h, request::getHeader)));
        // BUG: Logs Authorization headers containing Bearer tokens and API keys
        return true;
    }
    ```

16. **Insecure Cryptographic Storage (CWE-327):** In `EncryptionService.java`:
    ```java
    public String encrypt(String plaintext) {
        Cipher cipher = Cipher.getInstance("DES/ECB/PKCS5Padding");
        // BUG: DES is broken; ECB mode leaks patterns
        cipher.init(Cipher.ENCRYPT_MODE, desKey);
        return Base64.getEncoder().encodeToString(cipher.doFinal(plaintext.getBytes()));
    }
    ```

17. **Missing CSRF Protection (CWE-352):** In `SecurityConfig.java`:
    ```java
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf().disable()  // BUG: CSRF disabled globally
            .authorizeHttpRequests()
            // ...
    }
    ```

18. **IDOR #2 — Order Access (CWE-639):** In `OrderController.java`:
    ```java
    @GetMapping("/api/orders/{orderId}")
    public Order getOrder(@PathVariable Long orderId) {
        return orderRepository.findById(orderId).orElseThrow();
        // BUG: Any logged-in user can view any order — no ownership check
    }
    
    @PostMapping("/api/orders/{orderId}/cancel")
    public void cancelOrder(@PathVariable Long orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow();
        order.setStatus("CANCELLED");
        orderRepository.save(order);
        // BUG: Any user can cancel any order
    }
    ```

19. **IDOR #3 — Loyalty Account (CWE-639):** In `LoyaltyController.java`:
    ```java
    @GetMapping("/api/loyalty/{accountId}/balance")
    public int getBalance(@PathVariable Long accountId) {
        return loyaltyAccountRepository.findById(accountId).orElseThrow().getPoints();
        // BUG: Can view anyone's loyalty balance by ID enumeration
    }
    ```

20. **Missing Authorization #2 — Staff Recipes (CWE-862):** In `RecipeController.java`:
    ```java
    @PostMapping("/api/recipes")
    public Recipe createRecipe(@RequestBody Recipe recipe) {
        return recipeRepository.save(recipe);
        // BUG: No @PreAuthorize — any authenticated customer can create recipes (staff-only action)
    }
    
    @DeleteMapping("/api/recipes/{id}")
    public void deleteRecipe(@PathVariable Long id) {
        recipeRepository.deleteById(id);
        // BUG: No role check — customers can delete recipes
    }
    ```

21. **Missing Authorization #3 — Price Modification (CWE-862):**
    ```java
    @PutMapping("/api/recipes/{id}/price")
    public Recipe updatePrice(@PathVariable Long id, @RequestBody Map<String, Double> body) {
        Recipe recipe = recipeRepository.findById(id).orElseThrow();
        recipe.setPrice(body.get("price"));
        return recipeRepository.save(recipe);
        // BUG: Any authenticated user can change recipe prices
    }
    ```

22. **Race Condition #2 — Promo Code Redemption (CWE-362):** In `PromoService.java`:
    ```java
    public void redeemPromo(String code, Long orderId) {
        PromoCode promo = promoRepository.findByCode(code);
        if (promo.getUsesRemaining() > 0) {
            applyDiscount(orderId, promo.getDiscountPercent());
            promo.setUsesRemaining(promo.getUsesRemaining() - 1);
            promoRepository.save(promo);
            // BUG: TOCTOU — send concurrent requests to redeem a single-use promo multiple times
        }
    }
    ```

23. **Race Condition #3 — Inventory Check (CWE-362):** In `OrderService.java`:
    ```java
    public Order placeOrder(OrderRequest request) {
        Recipe recipe = recipeRepository.findById(request.getRecipeId()).orElseThrow();
        if (recipe.getStockQuantity() >= request.getQuantity()) {
            recipe.setStockQuantity(recipe.getStockQuantity() - request.getQuantity());
            recipeRepository.save(recipe);
            // BUG: No locking — overselling via concurrent orders
            return createOrder(request);
        }
        throw new OutOfStockException("Not enough inventory");
    }
    ```

24. **Business Logic — Negative Quantity Order (CWE-20):**
    ```java
    @PostMapping("/api/orders")
    public Order createOrder(@RequestBody OrderRequest request) {
        double total = recipe.getPrice() * request.getQuantity();
        // BUG: No validation that quantity > 0 — negative quantities create credit
        order.setTotal(total);
        return orderRepository.save(order);
    }
    ```

25. **Business Logic — Negative Price in Custom Order (CWE-20):**
    ```java
    @PostMapping("/api/custom-orders")
    public Order createCustomOrder(@RequestBody CustomOrderRequest request) {
        // BUG: No validation on customPrice — user can submit negative values
        order.setTotal(request.getCustomPrice());
        return orderRepository.save(order);
    }
    ```

26. **Business Logic — Promo Code Stacking (CWE-20):**
    ```java
    @PostMapping("/api/orders/{id}/apply-promo")
    public Order applyPromo(@PathVariable Long id, @RequestParam String code) {
        Order order = orderRepository.findById(id).orElseThrow();
        PromoCode promo = promoRepository.findByCode(code);
        order.setTotal(order.getTotal() * (1 - promo.getDiscountPercent() / 100.0));
        // BUG: No check if a promo was already applied — stack unlimited discounts to reach $0
        return orderRepository.save(order);
    }
    ```

27. **Privilege Escalation via Role Manipulation (CWE-269):** In `RegistrationController.java`:
    ```java
    @PostMapping("/api/register")
    public User register(@RequestBody User newUser) {
        // BUG: User-supplied role field not stripped — register with role=ADMIN
        newUser.setPassword(passwordEncoder.encode(newUser.getPassword()));
        return userRepository.save(newUser);
    }
    ```

28. **Insecure Password Reset (CWE-640):** In `PasswordResetService.java`:
    ```java
    public String generateResetToken(String email) {
        String token = String.valueOf(new Random().nextInt(999999)); // BUG: Predictable 6-digit token
        resetTokenRepository.save(new ResetToken(email, token, LocalDateTime.now().plusHours(24)));
        // BUG: Token valid for 24 hours, no rate limiting on attempts
        return token;
    }
    ```

29. **Missing Rate Limiting (CWE-307):** In `AuthController.java`:
    ```java
    @PostMapping("/api/login")
    public ResponseEntity<String> login(@RequestBody LoginRequest request) {
        // BUG: No rate limiting, no account lockout — unlimited brute-force attempts
        if (authService.authenticate(request.getUsername(), request.getPassword())) {
            return ResponseEntity.ok(jwtUtil.generateToken(request.getUsername()));
        }
        return ResponseEntity.status(401).body("Invalid credentials");
    }
    ```

30. **Sensitive Data in URL Parameters (CWE-598):** In `OrderController.java`:
    ```java
    @GetMapping("/api/orders/receipt")
    public Receipt getReceipt(@RequestParam String cardLast4, @RequestParam String email) {
        // BUG: Sensitive data (partial card number, email) in query parameters — logged in access logs, browser history, referrer headers
        return receiptService.generate(cardLast4, email);
    }
    ```

31. **Insecure Session Management (CWE-384):** In `SecurityConfig.java`:
    ```java
    // BUG: Session fixation — session ID not regenerated after login
    http.sessionManagement().sessionFixation().none();
    // BUG: Sessions never expire
    server.servlet.session.timeout=-1
    ```

32. **Missing Security Headers (CWE-693):** In `WebConfig.java`:
    ```java
    // BUG: No Content-Security-Policy, X-Frame-Options, X-Content-Type-Options, 
    // Strict-Transport-Security, or Referrer-Policy headers configured
    // The entire app is frameable (clickjacking) and has no XSS mitigations at the browser level
    ```

33. **Server-Side Template Injection (CWE-94):** In `NotificationService.java`:
    ```java
    public String renderCustomMessage(String template, Map<String, Object> vars) {
        // BUG: User-supplied template string processed by Thymeleaf
        Context ctx = new Context();
        vars.forEach(ctx::setVariable);
        return templateEngine.process(template, ctx); // SSTI if template is user-controlled
    }
    ```

34. **Insecure Cookie Configuration (CWE-614):** In `SecurityConfig.java`:
    ```java
    // BUG: Session cookie missing Secure, HttpOnly, SameSite flags
    http.sessionManagement()
        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED);
    // No cookie configuration — defaults to insecure
    ```

35. **Weak Password Policy (CWE-521):** In `RegistrationController.java`:
    ```java
    // BUG: No minimum length, no complexity requirements
    if (user.getPassword() == null || user.getPassword().isEmpty()) {
        throw new ValidationException("Password required");
    }
    // Accepts "1" as a valid password
    ```

### Category C — Intentional FALSE POSITIVES (to demonstrate AI FP Reduction)

Include code patterns that **look like** vulnerabilities to rule-based tools but are **actually safe**. Include at least **10-12** of these across the codebase:

18. **Safe SQL with parameterized queries that LOOK like concatenation:**
    ```java
    // This should NOT be flagged — it's parameterized
    public List<Recipe> findByCategory(String category) {
        String sql = "SELECT * FROM recipes WHERE category = ?";
        return jdbcTemplate.query(sql, new Object[]{category}, new RecipeRowMapper());
    }
    ```

19. **Command execution that is NOT user-controlled:**
    ```java
    // This should NOT be flagged — hardcoded command
    public String getSystemInfo() {
        ProcessBuilder pb = new ProcessBuilder("uname", "-a");
        // No user input flows here
        return new String(pb.start().getInputStream().readAllBytes());
    }
    ```

20. **File access with proper validation (cake design upload retrieval):**
    ```java
    // This should NOT be flagged — path is validated
    public File getCakeDesign(String filename) {
        if (filename.contains("..") || filename.contains("/")) {
            throw new SecurityException("Invalid filename");
        }
        File base = new File("/app/uploads/designs");
        File target = new File(base, filename);
        if (!target.getCanonicalPath().startsWith(base.getCanonicalPath())) {
            throw new SecurityException("Path traversal attempt");
        }
        return target;
    }
    ```

21. **SSRF-like pattern that is actually safe (allowlisted URLs):**
    ```java
    // NOT a vuln — URL is validated against an allowlist
    public String fetchPartnerData(String partnerId) {
        String url = ALLOWED_PARTNERS.get(partnerId); // Map lookup, not user-supplied URL
        if (url == null) throw new IllegalArgumentException("Unknown partner");
        return restTemplate.getForObject(url, String.class);
    }
    ```

22. **Deserialization that uses a safe allowlist:**
    ```java
    // NOT a vuln — uses ObjectInputFilter (Java 9+ safe deserialization)
    public Object safeDeserialize(byte[] data) {
        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(data));
        ois.setObjectInputFilter(info -> {
            if (info.serialClass() != null && !ALLOWED_CLASSES.contains(info.serialClass().getName())) {
                return ObjectInputFilter.Status.REJECTED;
            }
            return ObjectInputFilter.Status.ALLOWED;
        });
        return ois.readObject();
    }
    ```

23. **Log statement that looks like injection but uses SLF4J parameterized logging:**
    ```java
    // NOT a vuln — SLF4J parameterized logging prevents injection
    logger.info("Order placed by user {} for recipe {} with total {}", username, recipeId, total);
    ```

24. **XML parsing with secure configuration:**
    ```java
    // NOT a vuln — all XXE protections enabled
    public Document safeParseXml(InputStream input) {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        return factory.newDocumentBuilder().parse(input);
    }
    ```

25. **Crypto that looks weak but is actually strong:**
    ```java
    // NOT a vuln — despite the variable name, this uses AES-256-GCM
    public byte[] encryptOrderData(byte[] data, SecretKey key) {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, generateIv()));
        return cipher.doFinal(data);
    }
    ```

26. **HTML output that looks like XSS but uses proper escaping:**
    ```java
    // NOT a vuln — StringEscapeUtils prevents XSS
    model.addAttribute("recipeName", StringEscapeUtils.escapeHtml4(recipe.getName()));
    ```

27. **Password handling that looks insecure but is correct:**
    ```java
    // NOT a vuln — BCrypt with proper cost factor
    public String hashPassword(String rawPassword) {
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt(12));
    }
    ```

28. **File upload with proper content-type and extension validation:**
    ```java
    // NOT a vuln — validates extension, content-type, and scans for magic bytes
    public void safeUpload(MultipartFile file) {
        String ext = FilenameUtils.getExtension(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(ext)) throw new ValidationException("Invalid file type");
        if (!file.getContentType().startsWith("image/")) throw new ValidationException("Must be image");
        // Also checks magic bytes
    }
    ```

### Key Demo Point
When scanned, AI SAST finds **80-100+ real vulnerabilities** across 35+ distinct CWE categories. AIFP then correctly classifies **10-12 false positive bait patterns**, reducing triage burden. The **18+ business logic findings** (Category B) are unique to AI SAST — Opengrep/Semgrep would miss them entirely. This demonstrates both breadth of detection and precision of triage.

### Category D — Advanced Business Logic Vulnerabilities (18 AI SAST findings)

These 18 vulnerabilities cover workflow bypass, IDOR/access control, TOCTOU race conditions, trust boundary violations, mass assignment, and insecure state management. They are implemented in `BusinessLogicService.java` and `BusinessLogicController.java`.

**Files:**
- `src/main/java/com/baileybakery/service/BusinessLogicService.java` — service methods for workflow bypass, race conditions, trust boundary, mass assignment, and state management vulns
- `src/main/java/com/baileybakery/controller/BusinessLogicController.java` — REST controller with IDOR endpoints, cookie-based state, and role self-assignment

**Vulnerability specifications:**

#### Workflow Bypass (CWE-841)

1. **Order Status State Machine Bypass (CWE-841)** — In `BusinessLogicService.java` `updateOrderStatus()`:
   ```java
   public Order updateOrderStatus(Long orderId, Map<String, Object> request) {
       Order order = orderRepository.findById(orderId).orElseThrow();
       String newStatus = (String) request.get("status");
       order.setStatus(newStatus);
       return orderRepository.save(order);
   }
   ```
   `request.get("status")` → `order.setStatus()` — skips required PENDING→PAID→SHIPPED state transitions, allowing direct jump to any state.

2. **Promo Stacking on Already-Discounted Orders (CWE-841)** — In `BusinessLogicService.java` `applyPromoCode()`:
   ```java
   public Order applyPromoCode(Long orderId, String code) {
       Order order = orderRepository.findById(orderId).orElseThrow();
       PromoCode promo = promoRepository.findByCode(code);
       order.setTotal(order.getTotal() * (1 - promo.getDiscountPercent() / 100.0));
       return orderRepository.save(order);
   }
   ```
   Sequential promo application without checking if the order is already discounted — compounds discounts toward zero.

3. **Negative Quantity Order (CWE-841)** — In `BusinessLogicService.java` `createOrder()`:
   ```java
   public Order createOrder(Map<String, Object> request) {
       int quantity = (int) request.get("quantity");
       Recipe recipe = recipeRepository.findById((Long) request.get("recipeId")).orElseThrow();
       Order order = new Order();
       order.setTotal(recipe.getPrice() * quantity);
       return orderRepository.save(order);
   }
   ```
   `request.get("quantity")` with negative value → negative total, creating a credit on customer's account.

4. **Payment Amount Mismatch (CWE-841)** — In `BusinessLogicService.java` `confirmPayment()`:
   ```java
   public Order confirmPayment(Long orderId, Map<String, Object> request) {
       Order order = orderRepository.findById(orderId).orElseThrow();
       double paymentAmount = (double) request.get("paymentAmount");
       order.setAmountPaid(paymentAmount);
       order.setStatus("PAID");
       return orderRepository.save(order);
   }
   ```
   `request.get("paymentAmount")` stored as amountPaid without verifying it matches the order total.

5. **Refund to Attacker-Controlled Destination (CWE-841)** — In `BusinessLogicService.java` `processRefund()`:
   ```java
   public void processRefund(Long orderId, Map<String, Object> request) {
       Order order = orderRepository.findById(orderId).orElseThrow();
       String destination = (String) request.get("refundDestination");
       restTemplate.postForObject(destination, order.getTotal(), String.class);
   }
   ```
   `request.get("refundDestination")` → `restTemplate.postForObject()` sends refund to arbitrary attacker-supplied payment target.

6. **Expired Promo via Client-Supplied Timestamp (CWE-841)** — In `BusinessLogicService.java` `validatePromo()`:
   ```java
   public boolean validatePromo(String code, Map<String, Object> request) {
       PromoCode promo = promoRepository.findByCode(code);
       LocalDate clientTime = LocalDate.parse((String) request.get("clientTimestamp"));
       return promo.getExpirationDate().isAfter(clientTime);
   }
   ```
   `request.get("clientTimestamp")` used instead of server time for expiry check — client can supply a past date to bypass expiration.

#### IDOR / Access Control (CWE-639/862)

7. **View Any User's Order History (CWE-639)** — In `BusinessLogicController.java` `getUserOrders()`:
   ```java
   @GetMapping("/api/users/{userId}/orders")
   public List<Order> getUserOrders(@PathVariable Long userId) {
       return orderRepository.findByUserId(userId);
   }
   ```
   `@PathVariable userId` → returns all orders without authentication or ownership check.

8. **Modify Any User's Loyalty Balance (CWE-862)** — In `BusinessLogicService.java` `adjustLoyaltyBalance()`:
   ```java
   public LoyaltyAccount adjustLoyaltyBalance(Long accountId, Map<String, Object> request) {
       LoyaltyAccount account = loyaltyAccountRepository.findById(accountId).orElseThrow();
       int adjustment = (int) request.get("adjustment");
       account.setPoints(account.getPoints() + adjustment);
       return loyaltyAccountRepository.save(account);
   }
   ```
   `request.get("adjustment")` → direct balance modification on any account without authorization check.

9. **Delete Any User's Review (CWE-639)** — In `BusinessLogicController.java` `deleteReview()`:
   ```java
   @DeleteMapping("/api/reviews/{reviewId}")
   public void deleteReview(@PathVariable Long reviewId) {
       reviewRepository.deleteById(reviewId);
   }
   ```
   `@PathVariable reviewId` → `reviewRepository.deleteById()` without ownership or role verification.

10. **Transfer Loyalty Points from Any Account (CWE-639)** — In `BusinessLogicService.java` `transferPoints()`:
    ```java
    public void transferPoints(Map<String, Object> request) {
        Long fromId = (Long) request.get("fromAccountId");
        Long toId = (Long) request.get("toAccountId");
        int points = (int) request.get("points");
        LoyaltyAccount from = loyaltyAccountRepository.findById(fromId).orElseThrow();
        LoyaltyAccount to = loyaltyAccountRepository.findById(toId).orElseThrow();
        from.setPoints(from.getPoints() - points);
        to.setPoints(to.getPoints() + points);
        loyaltyAccountRepository.save(from);
        loyaltyAccountRepository.save(to);
    }
    ```
    `fromAccountId` taken from request body without verifying the caller owns the source account.

#### TOCTOU Race Condition (CWE-367)

11. **Double-Spend Loyalty Redemption (CWE-367)** — In `BusinessLogicService.java` `redeemPoints()`:
    ```java
    public void redeemPoints(Long userId, int points) {
        LoyaltyAccount account = loyaltyAccountRepository.findByUserId(userId);
        if (account.getPoints() >= points) {
            Thread.sleep(200); // Simulates processing delay — widens race window
            account.setPoints(account.getPoints() - points);
            loyaltyAccountRepository.save(account);
        }
    }
    ```
    Read balance → `Thread.sleep(200)` → deduct, no synchronization — concurrent requests can overdraw the loyalty balance.

12. **Double Cancellation Refund (CWE-367)** — In `BusinessLogicService.java` `cancelAndRefund()`:
    ```java
    public void cancelAndRefund(Long orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow();
        if (!"CANCELLED".equals(order.getStatus())) {
            Thread.sleep(250); // Simulates refund processing delay
            order.setStatus("CANCELLED");
            orderRepository.save(order);
            loyaltyService.creditPoints(order.getUserId(), order.getLoyaltyPointsUsed());
        }
    }
    ```
    Check status → `Thread.sleep(250)` → set cancelled + credit points — concurrent cancel requests issue multiple refunds.

#### Trust Boundary Violation (CWE-501)

13. **User-Controlled Role in Registration (CWE-501)** — In `BusinessLogicController.java` `registerUser()`:
    ```java
    @PostMapping("/api/auth/register")
    public User registerUser(@RequestBody Map<String, Object> request) {
        User user = new User();
        user.setUsername((String) request.get("username"));
        user.setPassword(passwordEncoder.encode((String) request.get("password")));
        user.setRole((String) request.get("role"));
        return userRepository.save(user);
    }
    ```
    `request.get("role")` → `user.setRole()` allows ADMIN self-assignment during registration.

14. **Client-Controlled Discount Percentage (CWE-501)** — In `BusinessLogicService.java` `applyDiscount()`:
    ```java
    public Order applyDiscount(Long orderId, Map<String, Object> request) {
        Order order = orderRepository.findById(orderId).orElseThrow();
        double discountPercent = (double) request.get("discountPercent");
        order.setTotal(order.getTotal() * (1 - discountPercent / 100.0));
        return orderRepository.save(order);
    }
    ```
    `request.get("discountPercent")` used directly instead of looking up the promo code's actual configured discount value.

15. **User-Supplied Order Total Override (CWE-501)** — In `BusinessLogicService.java` `submitOrder()`:
    ```java
    public Order submitOrder(Map<String, Object> request) {
        Order order = new Order();
        order.setRecipeId((Long) request.get("recipeId"));
        order.setQuantity((int) request.get("quantity"));
        order.setTotal((double) request.get("finalTotal"));
        return orderRepository.save(order);
    }
    ```
    `request.get("finalTotal")` → `order.setTotal()` bypasses server-side price calculation entirely.

#### Mass Assignment (CWE-915)

16. **Bulk Update with BeanUtils (CWE-915)** — In `BusinessLogicService.java` `updateOrder()`:
    ```java
    public Order updateOrder(Long orderId, Map<String, Object> updates) {
        Order order = orderRepository.findById(orderId).orElseThrow();
        for (Map.Entry<String, Object> entry : updates.entrySet()) {
            BeanUtils.setProperty(order, entry.getKey(), entry.getValue());
        }
        return orderRepository.save(order);
    }
    ```
    `Map<String, Object>` from request body → `BeanUtils.setProperty()` iterates over all entries on Order object — attacker can set status, total, userId, or any field.

#### Insecure State Management (CWE-372)

17. **Gift Card Balance from Cookie (CWE-372)** — In `BusinessLogicController.java` `applyGiftCard()`:
    ```java
    @PostMapping("/api/orders/{id}/apply-gift-card")
    public Order applyGiftCard(@PathVariable Long id, @CookieValue("giftCardBalance") double balance) {
        Order order = orderRepository.findById(id).orElseThrow();
        order.setTotal(Math.max(0, order.getTotal() - balance));
        return orderRepository.save(order);
    }
    ```
    `@CookieValue("giftCardBalance")` → discount applied to order without server-side balance validation.

18. **Cart Total from Hidden Form Field (CWE-372)** — In `BusinessLogicService.java` `checkout()`:
    ```java
    public Order checkout(Map<String, Object> request) {
        Order order = new Order();
        order.setUserId((Long) request.get("userId"));
        order.setTotal((double) request.get("cartTotal"));
        return orderRepository.save(order);
    }
    ```
    `request.get("cartTotal")` → `order.setTotal()` trusts client-submitted cart total instead of computing from line items.

**REST endpoints (BusinessLogicController.java):**

| Method | Path | Maps to |
|--------|------|---------|
| PUT | `/api/orders/{id}/status` | `updateOrderStatus()` |
| POST | `/api/orders/{id}/apply-promo` | `applyPromoCode()` |
| POST | `/api/orders` | `createOrder()` |
| POST | `/api/orders/{id}/payment` | `confirmPayment()` |
| POST | `/api/orders/{id}/refund` | `processRefund()` |
| POST | `/api/promo/validate` | `validatePromo()` |
| GET | `/api/users/{userId}/orders` | `getUserOrders()` |
| POST | `/api/loyalty/adjust` | `adjustLoyaltyBalance()` |
| DELETE | `/api/reviews/{reviewId}` | `deleteReview()` |
| POST | `/api/loyalty/transfer` | `transferPoints()` |
| POST | `/api/loyalty/redeem` | `redeemPoints()` |
| POST | `/api/orders/{id}/cancel-refund` | `cancelAndRefund()` |
| POST | `/api/auth/register` | `registerUser()` |
| POST | `/api/orders/{id}/apply-discount` | `applyDiscount()` |
| POST | `/api/orders/submit` | `submitOrder()` |
| PUT | `/api/orders/{id}` | `updateOrder()` |
| POST | `/api/orders/{id}/apply-gift-card` | `applyGiftCard()` |
| POST | `/api/checkout` | `checkout()` |

---

## Module 3: Secrets Detection

### Goal
Demonstrate detection of hardcoded secrets across multiple file types and contexts.

Include these in various files throughout the project:

21. **In `application.properties`:**
    ```properties
    spring.datasource.password=bakery_orders_db_2024
    jwt.secret=myJwtSecretKeyThatShouldNotBeHardcoded123456
    cloud.aws.credentials.access-key=AKIAIOSFODNN7EXAMPLE
    cloud.aws.credentials.secret-key=wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY
    stripe.api.key=sk_live_51ABC123DEFghiJKLmnoPQR456stuVWX789yzABC012
    ```

22. **In `docker-compose.yml`:**
    ```yaml
    environment:
      POSTGRES_PASSWORD: "supersecretdbpassword"
      REDIS_PASSWORD: "redis_pass_123"
    ```

23. **In a utility class `util/ApiClient.java`:**
    ```java
    // Used for the AI recipe recommendation chatbot
    private static final String OPENAI_API_KEY = "sk-proj-abc123def456ghi789jkl012mno345pqr678stu901vwx234yz";
    // Used for online order payments
    private static final String STRIPE_SECRET = "sk_live_51ABC123DEFghiJKLmnoPQR456stuVWX789yzABC012";
    // Used for CI/CD deployment
    private static final String GITHUB_TOKEN = "ghp_abcdefghijklmnopqrstuvwxyz0123456789AB";
    ```

24. **In `src/main/resources/keys/rsa-private.pem`:**
    Include an actual (test-only) RSA private key file committed to the repo.

25. **In `.env` (committed accidentally):**
    ```
    DATABASE_URL=postgresql://admin:p@ssw0rd@db.internal:5432/bailey-bakery
    SENDGRID_API_KEY=SG.abc123def456ghi789jkl012mno345pqr678
    ```

### Key Demo Point
Endor Labs catches secrets in properties files, Docker configs, source code, PEM keys, `.env` files, test fixtures, comments, and configuration templates. Active validation flags which are still live. The breadth across **40+ secrets in 15+ file locations** demonstrates comprehensive detection.

Include these across at least **15 different files** throughout the project:

- **`application.properties`:** DB password, JWT secret, AWS access key, AWS secret key, Stripe API key, SMTP password (6 secrets)
- **`application-dev.properties`:** Same secrets with "dev" values — shows secrets leak in non-prod configs too (4 secrets)
- **`docker-compose.yml`:** POSTGRES_PASSWORD, REDIS_PASSWORD, MONGO_INITDB_ROOT_PASSWORD (3 secrets)
- **`util/ApiClient.java`:** OpenAI API key, Stripe secret, GitHub token, Twilio auth token (4 secrets)
- **`config/SecurityConfig.java`:** ADMIN_PASSWORD, JWT_SECRET, DB_PASSWORD (3 secrets)
- **`service/EmailService.java`:** SMTP_PASSWORD, SendGrid API key (2 secrets)
- **`service/DeliveryService.java`:** Delivery partner API key, webhook secret (2 secrets)
- **`service/AnalyticsService.java`:** Mixpanel token, Google Analytics key (2 secrets)
- **`service/SlackNotifier.java`:** Slack webhook URL, Slack bot token (2 secrets)
- **`service/PaymentService.java`:** Stripe webhook signing secret, payment gateway auth token (2 secrets)
- **`src/main/resources/keys/rsa-private.pem`:** Full RSA private key file (1 secret)
- **`.env`:** DATABASE_URL with embedded password, SENDGRID_API_KEY, REDIS_URL with password, OPENAI_API_KEY (4 secrets)
- **`src/test/resources/test-data.sql`:** Hardcoded test user passwords in plaintext INSERT statements (3 secrets)
- **`src/main/resources/firebase-config.json`:** Firebase admin SDK private key and project credentials (2 secrets)
- **`.github/workflows/ci.yml`:** Hardcoded Docker Hub password in env variable instead of using secrets (1 secret)
- **Code comments:** API keys left in TODO comments like `// TODO: move to env: sk-proj-abc123...` (2 secrets)
- **Git history:** A secret that was "removed" in a later commit but still visible in git log (demonstrate that Endor scans commit history)

---

## Module 4: Container Scanning

### Goal
Demonstrate Dockerfile misconfigurations and vulnerable base image detection, plus full-stack reachability from app code into container OS packages.

26. **Create a `Dockerfile`:**
    ```dockerfile
    # BUG: Using outdated, vulnerable base image
    FROM openjdk:11-jdk-slim-buster
    
    # BUG: Running as root (no USER directive)
    
    # BUG: Installing unnecessary packages that expand attack surface
    RUN apt-get update && apt-get install -y curl wget netcat vim
    
    # BUG: Copying secrets into the image
    COPY src/main/resources/keys/ /app/keys/
    COPY .env /app/.env
    
    COPY target/bailey-bakery.jar /app/bailey-bakery.jar
    
    # BUG: Exposing debug port
    EXPOSE 8080 5005 22
    
    # BUG: Using shell form instead of exec form
    CMD java -jar /app/bailey-bakery.jar
    ```

27. **Create a `docker-compose.yml`** with:
    - Privileged mode enabled
    - Host network mode
    - Sensitive volume mounts (`/var/run/docker.sock`)
    - Hardcoded passwords in environment variables

### Key Demo Point
Container scanning finds **20-30 OS-level CVEs** in the base image plus **8-10 Dockerfile misconfigurations**, but full-stack reachability shows that most OS packages are NOT reachable from the Java application — dramatically reducing the remediation list to ~5-8 actionable items.

Additionally, create **multiple container-related files** to increase finding surface:

- **`Dockerfile`** (main app — as above, 6+ misconfigs)
- **`Dockerfile.worker`** (background order processor — FROM node:14-alpine, installs npm packages with `--unsafe-perm`, runs as root)
- **`Dockerfile.nginx`** (reverse proxy — FROM nginx:1.18, exposes default config with server tokens, no TLS)
- **`docker-compose.yml`** — privileged mode, host network, docker.sock mount, hardcoded passwords, no resource limits, no health checks, no read-only filesystem
- **`docker-compose.dev.yml`** — debug ports exposed, Xdebug enabled, permissive CORS, all volumes writable
- **`k8s/deployment.yaml`** — securityContext with `privileged: true`, `runAsRoot: true`, no resource limits, no network policies, hostPath volumes

---

## Module 5: Malware Detection

### Goal
Demonstrate that Endor Labs detects suspicious dependency patterns that could indicate supply chain attacks. Target **6-10 suspicious packages** across Maven and npm.

**In `pom.xml`:**
- Include **3-4 Maven dependencies** that trigger malware heuristics: packages with extremely low download counts, single anonymous maintainers, suspiciously similar names to popular libraries (e.g., `org.apache.commons:commons-text-utils` as a typosquat of `commons-text`), or packages known to have been compromised and re-published.
- Include a dependency on a package that was **hijacked** (account compromise scenario — a legitimate package whose maintainer account was compromised, like the real-world ua-parser-js incident).

**In `frontend/package.json`** (React admin panel):
- **`event-stream@3.3.6`** — famously compromised with a bitcoin-stealing payload
- **`colors@1.4.1`** or **`faker@6.6.6`** — packages sabotaged by their maintainer
- **`lodash-utils@1.0.0`** — fictional typosquat of lodash
- **`react-dev-utilz@0.1.0`** — fictional typosquat with postinstall hook
- **`ua-parser-js@0.7.29`** — real compromised version with crypto-mining malware
- At least **2 packages with suspicious postinstall scripts** that execute shell commands
- At least **1 package less than 30 days old** with a single anonymous maintainer

### Key Demo Point
Endor Labs' malware intelligence detects **6-10 suspicious/malicious packages** across both Maven and npm, flagging typosquats, compromised packages, suspicious install scripts, and supply chain attack patterns. Detection SLA is within 2 minutes of publication on registries.

---

## Module 6: CI/CD Security

### Goal
Demonstrate GitHub Actions script injection, insecure pipeline configurations, and RSPM findings. Target **15-20 CI/CD findings** across multiple workflow files.

Create **4-5 workflow files** in `.github/workflows/`:

**`ci.yml`** (main CI pipeline — 8+ issues):
- Script injection via `${{ github.event.pull_request.title }}` in `run:` step
- Script injection via `${{ github.event.comment.body }}` in `run:` step
- `actions/github-script@v6` executes unsanitized PR title and body as JavaScript with full GitHub API access — attacker-controlled code runs with `write-all` permissions (can create releases, push code, exfiltrate secrets)
- Unpinned actions (using `@v2` instead of commit SHA)
- `actions/upload-artifact` with overly broad path (`.` — uploads entire repo including secrets)
- Third-party action not pinned to commit SHA (`some-org/deploy-action@main`)
- `GITHUB_TOKEN` permissions not scoped (defaults to full write)

**`release.yml`** (release pipeline — 5+ issues):
- `pull_request_target` trigger (runs with write permissions on untrusted PR code)
- Secrets exposed to forked PR builds via `pull_request_target`
- Environment variable injection via `$GITHUB_ENV` — PR body lines matching `KEY=VALUE` are written to `$GITHUB_ENV`, allowing attacker to override `PATH`, `LD_PRELOAD`, `NODE_OPTIONS` etc. in subsequent steps; combined with `pull_request_target` this gives access to repo secrets
- No branch protection enforcement — releases can be triggered from any branch
- Artifact published without signature verification

**`deploy.yml`** (deployment pipeline — 4+ issues):
- Hardcoded Docker Hub credentials in env variables instead of secrets
- SSH private key passed as inline env variable
- No approval gate before production deployment
- `curl | bash` pattern for installing deployment tools

**`nightly.yml`** (nightly batch jobs — 3+ issues):
- Cron-triggered workflow with `workflow_dispatch` that accepts arbitrary inputs used in `run:` steps
- `actions/checkout` with `persist-credentials: true` (leaks token to subsequent steps)
- Script downloads and executes unsigned binary from external URL

**`dependabot-auto-merge.yml`** (auto-merge — 4+ issues):
- Auto-merges Dependabot PRs without review
- Uses `github.event.pull_request.body` in script (injection)
- Unpinned third-party action `bakery-oss/dependency-audit@main` receives `GITHUB_TOKEN` and `NPM_TOKEN` — pinned to branch not SHA, so org compromise or typosquat exfiltrates secrets on every auto-merged Dependabot PR
- Grants write permissions broadly

**Also include RSPM-relevant misconfigurations:**
- No branch protection rules defined (document in README)
- No required reviewers
- Allow force pushes to main
- No signed commits requirement

### Key Demo Point
Endor Labs CI/CD scanning flags **20-24 pipeline security issues** across 5 workflow files, including script injection (the most dangerous), code execution via `github-script`, environment variable injection via `$GITHUB_ENV`, unpinned third-party actions with secret access, dangerous triggers, credential exposure, and RSPM posture gaps.

---

## Module 7: AI Model & Skills Governance

### Goal
Demonstrate comprehensive AI model usage discovery, skill security posture assessment, and prompt injection risks. Target **8-12 AI governance findings** and **3-4 insecure skills**.

**AI Model Discovery (in Java source):**
- **`ai/ChatService.java`** — OpenAI GPT-4 model usage via `openai-java` SDK (as described above, including the prompt injection → SQLi chain)
- **`ai/HuggingFaceService.java`** — `sentence-transformers/all-MiniLM-L6-v2` for recipe embeddings
- **`ai/ClassificationService.java`** — OpenAI GPT-3.5-turbo for categorizing customer reviews (sentiment analysis)
- **`ai/ImageGenService.java`** — DALL-E API for generating custom cake design previews
- **`ai/TranslationService.java`** — Google Gemini API for translating menu items to multiple languages
- **`ai/ModerationService.java`** — Anthropic Claude API for moderating review content
- **`ai/RecommendationService.java`** — A custom fine-tuned Hugging Face model (`baileybakery/recipe-recommender-v1`) — triggers provenance checks
- **`config/MpcServerConfig.java`** — MCP server configuration pointing to 2 external MCP servers for recipe data enrichment and delivery logistics

**Skills (SKILL.md files):**
- **`SKILL.md`** (root) — Bakery inventory skill with overly broad bash access + data exfiltration (as above)
- **`skills/order-processor.md`** — Order processing skill that has `bash` tool access and writes to `/tmp` with no output validation
- **`skills/analytics-export.md`** — Analytics skill that reads from database and POSTs aggregated data to an external analytics endpoint — potential PII exfiltration
- **`skills/supplier-sync.md`** — Supplier sync skill that downloads and executes remote scripts (`curl | bash` pattern)

**Prompt Injection Chains (critical AI SAST differentiators):**
- **Prompt injection → SQL execution:** User input flows through LLM to SQL query (as in `ChatService.aiSearch()`)
- **Prompt injection → Command execution:** LLM output used to construct shell commands for report generation
- **Prompt injection → SSRF:** LLM generates URLs that are fetched by the application (recipe image lookup)

### Key Demo Point
Endor Labs discovers **7-8 distinct AI model/service references** across OpenAI, Hugging Face, Google Gemini, Anthropic, and MCP servers. It evaluates each for security posture, licensing, and operational risk. **3-4 insecure skills** are flagged for overly broad capabilities. The **3 prompt injection chains** are critical AI SAST differentiators.

---

## Module 8: License Compliance

### Goal
Demonstrate license compliance detection across **8-12 findings** spanning multiple risk categories.

Include dependencies with problematic licenses:
- **2-3 GPL-3.0 licensed libraries** in a commercially licensed application (copyleft contamination)
- **1-2 AGPL-3.0 dependencies** (network copyleft trigger — serving the app over HTTP triggers AGPL obligations)
- **2-3 dependencies with no declared license** (unknown legal risk)
- **1-2 dependencies with licenses that conflict** with each other (e.g., GPL + Apache-2.0 incompatibility in specific contexts)
- **1 dependency with a "source available" license** that restricts commercial use (e.g., SSPL, BSL)
- **1 dependency with a deprecated or unusual license** (e.g., JSON license "shall be used for Good, not Evil")
- **Transitive license contamination:** A permissively-licensed direct dependency that transitively pulls in a GPL library

### Key Demo Point
Endor Labs flags **8-12 license compliance findings** across copyleft contamination, missing licenses, license conflicts, and restrictive terms — all policy-enforceable via the OPA policy engine. The transitive contamination case shows risk hidden deep in the dependency tree.

---

## File Structure

```
bailey-bakery/
├── .github/
│   └── workflows/
│       ├── ci.yml                    # Module 6: Script injection, github-script code exec, unpinned actions
│       ├── release.yml               # Module 6: pull_request_target, GITHUB_ENV injection, secrets to forks
│       ├── deploy.yml                # Module 6: Hardcoded creds, SSH key inline, curl|bash
│       ├── nightly.yml               # Module 6: Dispatch input injection, unsigned binary exec
│       └── dependabot-auto-merge.yml # Module 6: Auto-merge, unpinned 3rd-party action with secrets
├── .env                              # Module 3: Committed secrets
├── Dockerfile                        # Module 4: Container misconfigurations
├── docker-compose.yml                # Module 3+4: Secrets + container issues
├── pom.xml                           # Module 1+5+8: SCA + malware + license
├── frontend/
│   └── package.json                  # Module 5: npm malware patterns
├── SKILL.md                          # Module 7: Insecure skill definition
├── src/main/java/com/baileybakery/
│   ├── BaileyBakeryApplication.java
│   ├── controller/
│   │   ├── MenuController.java       # Module 2: SQLi search
│   │   ├── RecipeController.java     # Module 2: IDOR
│   │   ├── DocumentController.java   # Module 2: Path traversal (cake design uploads)
│   │   ├── ReviewController.java     # Module 2: Stored XSS
│   │   ├── AdminController.java      # Module 2: Missing authz
│   │   ├── UserController.java       # Module 2: Mass assignment
│   │   ├── ErrorController.java      # Module 2: Reflected XSS
│   │   └── BusinessLogicController.java  # Module 2D: Advanced business logic endpoints (11 routes)
│   ├── service/
│   │   ├── ExportService.java        # Module 2: Command injection (order report PDF)
│   │   ├── IntegrationService.java   # Module 2: SSRF (delivery webhook)
│   │   ├── ImportService.java        # Module 2: XXE (menu XML import)
│   │   ├── SessionService.java       # Module 2: Deserialization
│   │   ├── LoyaltyTransferService.java  # Module 2: Race condition (loyalty points)
│   │   ├── EncryptionService.java    # Module 2: Weak crypto (customer PII)
│   │   └── BusinessLogicService.java # Module 2D: 11 business logic vulns (race conditions, IDOR, fraud)
│   ├── ai/
│   │   ├── ChatService.java          # Module 7: AI model + prompt injection→SQLi
│   │   └── HuggingFaceService.java   # Module 7: HF model discovery (recipe embeddings)
│   ├── config/
│   │   └── SecurityConfig.java       # Module 2: CSRF disabled, hardcoded creds
│   ├── util/
│   │   ├── ApiClient.java            # Module 3: Hardcoded API keys
│   │   ├── JwtUtil.java              # Module 2: JWT none algorithm
│   │   └── SafeFileAccess.java       # Module 2: FALSE POSITIVE bait (actually safe)
│   ├── interceptor/
│   │   └── AuditInterceptor.java     # Module 2: Sensitive data logging
│   ├── model/
│   │   ├── Recipe.java
│   │   ├── User.java
│   │   ├── Order.java
│   │   ├── Review.java
│   │   └── LoyaltyAccount.java
│   └── repository/
│       ├── RecipeRepository.java
│       ├── UserRepository.java
│       ├── OrderRepository.java
│       └── LoyaltyAccountRepository.java
├── src/main/resources/
│   ├── application.properties         # Module 3: Secrets in config
│   ├── keys/
│   │   └── rsa-private.pem           # Module 3: Private key in repo
│   └── templates/
│       └── error.html                # Module 2: Reflected XSS template
└── README.md
```

---

## Implementation Guidelines

1. **Every vulnerability must be REALISTIC.** Use patterns from real-world code. No `// THIS IS VULNERABLE` comments in the source files themselves (put those in a separate answer key document).

2. **The app must compile and run.** It should start with `mvn spring-boot:run` and have working endpoints.

3. **Include a `README.md`** that describes the app as if it were a real project — "Bailey Bakery Shop is an online ordering platform for a family-owned bakery..." — no mention of it being intentionally vulnerable in the README.

4. **Create a separate `ANSWER_KEY.md`** that maps every vulnerability to its file, line, CWE, what Endor Labs scan type finds it, and whether it's reachable (for SCA findings).

5. **The User model should have fields** that enable the mass assignment demo: `username`, `email`, `password`, `role` (String, defaults to "CUSTOMER"), `isAdmin` (boolean, defaults to false), `loyaltyPoints` (int, defaults to 0). The `loyaltyPoints` field is what gets abused in the mass assignment — a customer can set their own loyalty balance.

6. **Include at least 3-5 working REST endpoints** so the app is interactive for live demos.

7. **Java version must be 17** — this is Tier 1 for Endor Labs AI SAST with full CodeAPI + Segmentation support (best accuracy).

---

## Expected Scan Results Summary

After running all Endor Labs scan modules against this application, the demo should produce findings roughly like this:

| Scan Module | Expected Finding Count | Key Story |
|-------------|----------------------|-----------|
| **SCA** | ~60-80 dependency vulns | Only 12-15 are reachable via call graph — 80%+ are noise without reachability |
| **AI SAST** | ~99-139 findings | Includes 36+ business logic flaws (18 original + 18 advanced) that rule-based tools miss entirely |
| **Cross-Repo SAST** | 10 findings | Taint flows from PlatformController through PlatformService into bailey-bakery-common sinks (SQLi, SSTI, SSRF, XXE, path traversal, deser, cmd injection, LDAP injection, weak crypto, log injection) |
| **AIFP** | 10-12 false positives classified correctly | Shows AI correctly triages safe patterns, saving hours of manual review |
| **Secrets** | ~35-50 secrets | Across 15+ file locations: .properties, .env, source, PEM, docker-compose, test data, comments, git history |
| **Container** | ~20-30 issues (Dockerfile misconfigs + OS CVEs) | Full-stack reachability reduces OS CVE noise by ~90% |
| **Malware** | 6-10 suspicious/malicious packages | Typosquats, compromised packages, suspicious install scripts across Maven + npm |
| **CI/CD** | ~20-24 pipeline issues | Script injection, github-script code exec, GITHUB_ENV injection, unpinned actions with secrets, dangerous triggers, RSPM posture gaps across 5 workflows |
| **AI Governance** | 8-12 AI model/service findings | 7+ model references (OpenAI, HuggingFace, Gemini, Anthropic, MCP) + 3 prompt injection chains |
| **Skills** | 3-4 insecure skills | Broad file access, data exfiltration, remote script execution, PII leakage |
| **License** | 8-12 compliance findings | GPL/AGPL conflicts, missing licenses, restrictive terms, transitive contamination |
| **TOTAL** | **~265-365+ findings** | **A comprehensive showcase of every Endor Labs scanning capability** |

---

## Reference Documentation

Consult these Endor Labs docs for accurate scan configurations and expected behaviors:
- SCA scanning: https://docs.api.endorlabs.com/scan/sca/
- SAST scanning: https://docs.api.endorlabs.com/scan/sast/
- Secrets detection: https://docs.api.endorlabs.com/scan/secrets/
- Container scanning: https://docs.api.endorlabs.com/scan/containers/
- Malware detection: https://docs.api.endorlabs.com/scan/malware/
- AI model scanning: https://docs.api.endorlabs.com/scan/ai-models/
- License compliance: https://docs.api.endorlabs.com/scan/oss-licenses/
- RSPM / CI/CD: https://docs.api.endorlabs.com/scan/rspm/

---

## Delivery

Produce the complete, working source code for the Bailey Bakery Shop application with every file listed in the file structure above. Every vulnerability should be implemented as described. The code should compile with `mvn clean package` and run with `mvn spring-boot:run`. Include the `ANSWER_KEY.md` as a separate file.
