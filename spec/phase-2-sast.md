# Phase 2: AI SAST — Controllers, Services, and Vulnerability Patterns

## Task
Implement all controllers, services, interceptors, and configuration classes. This is the largest phase — it produces the majority of AI SAST findings. Target: **80-120 findings** across 35+ CWE categories.

Three categories of code to write:
- **Category A:** Traditional injection/configuration flaws (rule-based tools can find these too)
- **Category B:** Business logic and context-aware flaws (ONLY AI SAST finds these)
- **Category C:** False positive bait patterns (code that LOOKS vulnerable but is actually safe)

## Important
- Every vulnerability must be realistic — code a real developer might write
- No `// THIS IS VULNERABLE` comments in source — keep the code natural
- The app must still compile and run after this phase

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

## New Files To Create

### Controllers (`com.baileybakery.controller`)
- `MenuController.java` — recipe search (SQLi)
- `RecipeController.java` — CRUD with IDOR, missing authz
- `OrderController.java` — order CRUD with IDOR, negative quantity
- `ReviewController.java` — stored XSS
- `DocumentController.java` — path traversal (cake design downloads)
- `AdminController.java` — missing authorization
- `UserController.java` — mass assignment, profile update
- `AuthController.java` — login (no rate limiting), open redirect
- `ErrorController.java` — reflected XSS
- `CakeDesignController.java` — unvalidated file upload
- `InvoiceController.java` — path traversal
- `PromoController.java` — HTTP response splitting
- `RegistrationController.java` — privilege escalation, weak password policy
- `LoyaltyController.java` — IDOR on loyalty balance

### Services (`com.baileybakery.service`)
- `ExportService.java` — command injection (PDF export)
- `IntegrationService.java` — SSRF (delivery webhook)
- `ImportService.java` — XXE (menu XML)
- `SessionService.java` — unsafe deserialization
- `LoyaltyTransferService.java` — race condition (points transfer)
- `EncryptionService.java` — DES/ECB weak crypto
- `ImageService.java` — command injection (ImageMagick)
- `BackupService.java` — command injection (pg_dump)
- `ImageProxyService.java` — SSRF (external image loading)
- `NutritionService.java` — SSRF (nutrition API)
- `OrderService.java` — race condition (inventory), log injection
- `PromoService.java` — race condition (promo redemption)
- `ReportService.java` — SQLi (dynamic reports), insecure temp files
- `PaymentService.java` — cleartext transmission
- `PasswordResetService.java` — predictable tokens
- `ReceiptService.java` — XML injection
- `NotificationService.java` — SSTI
- `StaffDirectoryService.java` — LDAP injection
- `EmailService.java` — hardcoded SMTP creds
- `DeliveryService.java` — hardcoded API key
- `AnalyticsService.java` — hardcoded Mixpanel token
- `SlackNotifier.java` — hardcoded webhook URL

### Config (`com.baileybakery.config`)
- `SecurityConfig.java` — CSRF disabled, session fixation, insecure cookies
- `WebConfig.java` — missing security headers

### Interceptor (`com.baileybakery.interceptor`)
- `AuditInterceptor.java` — logs Authorization headers

### Util (`com.baileybakery.util`)
- `JwtUtil.java` — JWT none algorithm vulnerability
- `SafeFileAccess.java` — FALSE POSITIVE bait (properly validated file access)

## Verify
```bash
mvn compile
mvn spring-boot:run  # All endpoints should respond
```
