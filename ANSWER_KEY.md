# Bailey Bakery Shop — Vulnerability Answer Key

**Classification:** INTERNAL USE ONLY — Do not share with customers.
**Total Intentional Findings:** ~304+

## Summary by Scan Module

| Scan Module | Finding Count | Categories |
|-------------|--------------|------------|
| SCA | 33 dependencies (15 reachable, 12 unreachable, 5 transitive groups, 1 cross-repo) | CVE-based, reachability analysis |
| AI SAST | 35 Traditional + 26 Business Logic + 18 Advanced Business Logic + 12 Cross-Repo (10 shop→common + 2 common→shop) + 11 FP Baits = 102 | CWE-79, 89, 78, 22, 918, 611, 502, 798, 601, 90, 117, 91, 113, 377, 434, 209, 319, 327, 352, 639, 862, 362, 915, 345, 532, 20, 269, 640, 307, 598, 384, 693, 94, 614, 521, 841, 367, 501, 372 |
| Secrets | 49 secrets across 16 files | CWE-798, CWE-312 |
| Container | 30+ | Dockerfile misconfigs, k8s misconfigs, compose misconfigs |
| Malware | 12 | Supply chain — typosquats, compromised, sabotaged |
| CI/CD | 24 | Script injection, unpinned actions, env injection, credential exposure, RSPM |
| AI Governance | 16 | 7 model refs, 3 prompt injection chains, 2 MCP servers, 4 skills |
| License | 10 | Copyleft, non-commercial, non-standard, proprietary |

---

## SCA Findings (Reachability)

### Group A — REACHABLE

| # | Dependency | Version | Key CVE | Reachable? | File That Makes It Reachable | Notes |
|---|-----------|---------|---------|------------|------------------------------|-------|
| 1 | jackson-databind | managed (~2.15.x) | CVE-2019-12384 (polymorphic deser) | YES | util/JsonDeserializerUtil.java | `enableDefaultTyping()` called |
| 2 | log4j-core | 2.14.1 | CVE-2021-44228 (Log4Shell) | YES | service/SearchService.java | User input logged via `logger.info()` |
| 3 | commons-collections | 3.2.1 | CVE-2015-7501 (deser gadget) | YES | util/CollectionTransformUtil.java | `InvokerTransformer` + `TransformedMap` used |
| 4 | struts2-core | 2.5.10 | CVE-2017-5638 (OGNL injection) | YES | legacy/LegacyOrderAction.java | Extends `ActionSupport`, processes input |
| 5 | commons-text | 1.9 | CVE-2022-42889 (Text4Shell) | YES | util/OrderConfirmationUtil.java | `StringSubstitutor.replace()` with user input |
| 6 | spring-webmvc | managed (~6.0.x) | CVE-2022-22965 (Spring4Shell) | YES | controller/*.java | Parameter binding to model objects |
| 7 | h2 | 2.1.210 | CVE-2022-23221 (JDBC URL RCE) | YES | service/DatabaseConfigService.java | Configurable JDBC URL via `DriverManager.getConnection()` |
| 8 | httpclient | 4.5.6 | CVE-2020-13956 (URI bypass) | YES | service/DeliveryIntegrationService.java | User-supplied URLs in `HttpGet` |
| 9 | jjwt | 0.9.0 | CVE-2018-1000531 (sig bypass) | YES | util/JwtUtil.java | `parseClaimsJws()` actively called |
| 10 | hibernate-core | 5.4.24.Final | CVE-2020-25638 (HQL injection) | YES | service/RecipeSearchService.java | Dynamic HQL with string concatenation |
| 11 | gson | 2.8.5 | CVE-2022-25647 (DoS) | YES | service/OrderDetailService.java | `fromJson()` with user-supplied JSON |
| 12 | postgresql | 42.3.1 | CVE-2022-21724 (JDBC RCE) | YES | service/PostgresConfigService.java | Configurable connection properties |
| 13 | poi-ooxml | 4.1.0 | CVE-2019-12415 (XXE) | YES | service/SpreadsheetImportService.java | `XSSFWorkbook` reads user-uploaded .xlsx |
| 14 | commons-io | 2.6 | CVE-2021-29425 (path traversal) | YES | util/FilePathUtil.java | `FilenameUtils.normalize()` with user paths |
| 15 | thymeleaf-spring5 | 3.0.11.RELEASE | CVE-2023-38286 (SSTI) | YES | service/TemplateRenderService.java | User input in fragment expression |

### Group B — NOT REACHABLE

| # | Dependency | Version | Key CVE | Reachable? | Safe Usage | Notes |
|---|-----------|---------|---------|------------|------------|-------|
| 16 | guava | 19.0 | Multiple | NO | `ImmutableList.of()`, `Strings.isNullOrEmpty()` | Only safe utility methods |
| 17 | bcprov-jdk15on | 1.60 | Cipher CVEs | NO | `Base64.toBase64String()` | Only Base64, never vulnerable ciphers |
| 18 | snakeyaml | 1.26 | CVE-2022-1471 (RCE via load) | NO | `Yaml.dump()` only | Vulnerable `load()` never called |
| 19 | netty-codec-http | 4.1.42.Final | HTTP CVEs | NO | `Version.identify()` | Only version info, no HTTP handling |
| 20 | commons-compress | 1.20 | CVE-2021-35515/16/17/36090 | NO | — | Declared but zero code calls |
| 21 | okhttp | 3.12.0 | CVE-2021-0341 (hostname bypass) | NO | — | Never called from production code |
| 22 | velocity-engine-core | 2.0 | CVE-2020-13936 (sandbox escape) | NO | — | Listed but app uses Thymeleaf instead |
| 23 | commons-beanutils | 1.9.3 | CVE-2019-10086 (property bypass) | NO | — | Only Spring's BeanUtils wrapper used |
| 24 | groovy | 2.4.15 | CVE-2020-17521 (temp dir hijack) | NO | — | No Groovy scripts evaluated |
| 25 | dom4j | 2.1.1 | CVE-2020-10683 (XXE) | NO | — | Only Hibernate internal usage |
| 26 | xstream | 1.4.17 | CVE-2021-39149 thru 39154 (RCE) | NO | — | Zero references in production code |
| 27 | sqlite-jdbc | 3.34.0 | CVE-2023-32697 (native lib RCE) | NO | — | Abandoned experiment, no connections |

### Group C — Transitive

| # | Parent Dependency | Transitive Risk | Notes |
|---|-------------------|-----------------|-------|
| 28 | spring-boot-starter-web | Vulnerable tomcat-embed-core, snappy-java | Inherited from Spring Boot 3.1.5 |
| 29 | spring-boot-starter-data-jpa | Vulnerable hibernate-core, byte-buddy, antlr | Inherited from Spring Boot 3.1.5 |
| 30 | spring-boot-starter-security | Vulnerable spring-security-core/web | Inherited from Spring Boot 3.1.5 |
| 31 | spring-boot-starter-mail | Vulnerable jakarta.mail | Inherited from Spring Boot 3.1.5 |
| 32 | poi-ooxml 4.1.0 | Vulnerable xmlbeans, commons-compress, batik | Each with own CVE chains |

### Group D — Cross-Repo

| # | Dependency | Version | Risk | Reachable? | File That Makes It Reachable | Notes |
|---|-----------|---------|------|------------|------------------------------|-------|
| 33 | bailey-bakery-common | 1.0.0 | 10 vuln sinks (SQLi, SSTI, SSRF, XXE, path traversal, deser, cmd injection, LDAP injection, weak crypto, log injection) | YES | service/PlatformService.java, controller/PlatformController.java | Internal shared library — all vulnerable utility methods are called with user-controlled input. Cross-repo taint analysis required. |

---

## AI SAST Findings

### Category A — Traditional (Rule-Based Tools Also Find)

| # | CWE | Vuln Name | File | Method | Severity |
|---|-----|-----------|------|--------|----------|
| 1 | CWE-89 | SQL Injection (search) | controller/MenuController.java | `search()` | Critical |
| 2 | CWE-78 | Command Injection (PDF export) | service/ExportService.java | `exportOrderReport()` | Critical |
| 3 | CWE-22 | Path Traversal (design download) | controller/DocumentController.java | `download()` | High |
| 4 | CWE-79 | Stored XSS (reviews) | controller/ReviewController.java | `addReview()` | High |
| 5 | CWE-79 | Reflected XSS (error page) | controller/ErrorPageController.java | `error()` | High |
| 6 | CWE-918 | SSRF (delivery webhook) | service/IntegrationService.java | `testDeliveryWebhook()` | High |
| 7 | CWE-611 | XXE (menu XML import) | service/ImportService.java | `parseMenuXml()` | High |
| 8 | CWE-502 | Insecure Deserialization | service/SessionService.java | `restoreSession()` | Critical |
| 9 | CWE-798 | Hardcoded Credentials | config/SecurityConfig.java | Class fields | High |
| 10 | CWE-89 | SQL Injection (order filter) | controller/OrderController.java | `getOrders()` | Critical |
| 11 | CWE-89 | SQL Injection (customer lookup) | controller/AdminController.java | `searchCustomers()` | Critical |
| 12 | CWE-89 | SQL Injection (sales report) | service/ReportService.java | `generateSalesReport()` | Critical |
| 13 | CWE-78 | Command Injection (ImageMagick) | service/ImageService.java | `resizeImage()` | Critical |
| 14 | CWE-78 | Command Injection (pg_dump) | service/BackupService.java | `backupDatabase()` | Critical |
| 15 | CWE-22 | Path Traversal (invoices) | controller/InvoiceController.java | `getInvoice()` | High |
| 16 | CWE-22 | Path Traversal — Zip Slip | service/BulkImportService.java | `extractZip()` | High |
| 17 | CWE-79 | DOM-based XSS | templates/search-results.html | `<script>` block | Medium |
| 18 | CWE-79 | Stored XSS (recipe name) | templates/admin/dashboard.html | `th:utext` | High |
| 19 | CWE-918 | SSRF (image proxy) | service/ImageProxyService.java | `proxyImage()` | High |
| 20 | CWE-918 | SSRF (nutrition API) | service/NutritionService.java | `fetchNutritionInfo()` | High |
| 21 | CWE-601 | Open Redirect | controller/AuthController.java | `loginPage()` | Medium |
| 22 | CWE-90 | LDAP Injection | service/StaffDirectoryService.java | `findStaff()` | High |
| 23 | CWE-117 | Log Injection | service/OrderService.java | `logOrderEvent()` | Medium |
| 24 | CWE-91 | XML Injection (receipts) | service/ReceiptService.java | `generateReceipt()` | Medium |
| 25 | CWE-113 | HTTP Response Splitting | controller/PromoController.java | `applyPromo()` | Medium |
| 26 | CWE-377 | Insecure Temp File | service/ReportService.java | `generateTempReport()` | Medium |
| 27 | CWE-434 | Unvalidated File Upload | controller/CakeDesignController.java | `uploadDesign()` | High |
| 28 | CWE-209 | Info Disclosure (stack trace) | controller/GlobalExceptionHandler.java | `handleError()` | Medium |
| 29 | CWE-319 | Cleartext Transmission | service/PaymentService.java | `processPayment()` | High |
| 30 | CWE-798 | Hardcoded Creds (SMTP) | service/EmailService.java | Class fields | High |
| 31 | CWE-798 | Hardcoded Creds (delivery key) | service/DeliveryService.java | Class fields | High |
| 32 | CWE-798 | Hardcoded Creds (Mixpanel) | service/AnalyticsService.java | Class fields | Medium |
| 33 | CWE-798 | Hardcoded Creds (Slack webhook) | service/SlackNotifier.java | Class fields | Medium |
| 34 | CWE-798 | Hardcoded Creds (API keys) | util/ApiClient.java | Class fields | Critical |
| 35 | CWE-94 | SSTI (notification) | service/NotificationService.java | `renderCustomMessage()` | Critical |

### Category B — Business Logic (AI SAST Only)

| # | CWE | Vuln Name | File | Method | Rule-Based Tool Finds? |
|---|-----|-----------|------|--------|----------------------|
| 1 | CWE-639 | IDOR — Recipe Access | controller/RecipeController.java | `getRecipe()` | **NO** |
| 2 | CWE-639 | IDOR — Recipe Update | controller/RecipeController.java | `updateRecipe()` | **NO** |
| 3 | CWE-862 | Missing AuthZ — Admin Users List | controller/AdminController.java | `getAllUsers()` | **NO** |
| 4 | CWE-862 | Missing AuthZ — Admin Delete User | controller/AdminController.java | `deleteUser()` | **NO** |
| 5 | CWE-362 | Race Condition — Points Transfer | service/LoyaltyTransferService.java | `transferPoints()` | **NO** |
| 6 | CWE-915 | Mass Assignment | controller/UserController.java | `updateProfile()` | **NO** |
| 7 | CWE-345 | JWT None Algorithm | util/JwtUtil.java | `validateToken()` | **NO** |
| 8 | CWE-532 | Sensitive Data Logging | interceptor/AuditInterceptor.java | `preHandle()` | **NO** |
| 9 | CWE-327 | Weak Crypto (DES/ECB) | service/EncryptionService.java | `encrypt()` | Partial |
| 10 | CWE-352 | Missing CSRF Protection | config/SecurityConfig.java | `filterChain()` | Partial |
| 11 | CWE-639 | IDOR — Order Access | controller/OrderController.java | `getOrder()` | **NO** |
| 12 | CWE-639 | IDOR — Order Cancel | controller/OrderController.java | `cancelOrder()` | **NO** |
| 13 | CWE-639 | IDOR — Loyalty Balance | controller/LoyaltyController.java | `getBalance()` | **NO** |
| 14 | CWE-862 | Missing AuthZ — Recipe Create | controller/RecipeController.java | `createRecipe()` | **NO** |
| 15 | CWE-862 | Missing AuthZ — Recipe Delete | controller/RecipeController.java | `deleteRecipe()` | **NO** |
| 16 | CWE-862 | Missing AuthZ — Price Change | controller/RecipeController.java | `updatePrice()` | **NO** |
| 17 | CWE-362 | Race Condition — Promo Redemption | service/PromoService.java | `redeemPromo()` | **NO** |
| 18 | CWE-362 | Race Condition — Inventory | service/OrderService.java | `placeOrder()` | **NO** |
| 19 | CWE-20 | Negative Quantity Order | controller/OrderController.java | `createOrder()` | **NO** |
| 20 | CWE-20 | Negative Price Custom Order | controller/OrderController.java | `createCustomOrder()` | **NO** |
| 21 | CWE-20 | Promo Code Stacking | service/OrderService.java | `applyPromo()` | **NO** |
| 22 | CWE-269 | Privilege Escalation (role) | controller/RegistrationController.java | `register()` | **NO** |
| 23 | CWE-640 | Insecure Password Reset | service/PasswordResetService.java | `generateResetToken()` | **NO** |
| 24 | CWE-307 | Missing Rate Limiting | controller/AuthController.java | `login()` | **NO** |
| 25 | CWE-598 | Sensitive Data in URL Params | controller/OrderController.java | `getReceipt()` | **NO** |
| 26 | CWE-384 | Session Fixation | config/SecurityConfig.java | `sessionFixation().none()` | Partial |
| 27 | CWE-693 | Missing Security Headers | config/WebConfig.java | (absent) | Partial |
| 28 | CWE-614 | Insecure Cookie Config | config/SecurityConfig.java | No cookie flags | **NO** |
| 29 | CWE-521 | Weak Password Policy | controller/RegistrationController.java | `register()` | **NO** |

### Category C — False Positive Baits

| # | What It Looks Like | Why It's Safe | File | Method |
|---|--------------------|---------------|------|--------|
| 1 | SQL Injection | Parameterized query with `?` placeholder | controller/MenuController.java | `findByCategory()` |
| 2 | Command Injection | Hardcoded command `uname -a`, no user input | service/ImageService.java | `getSystemInfo()` |
| 3 | Path Traversal | Canonical path validation + `..` check | util/SafeFileAccess.java | `getCakeDesign()` |
| 4 | SSRF | URL from allowlist map lookup, not user-supplied | service/IntegrationService.java | `fetchPartnerData()` |
| 5 | Deserialization | `ObjectInputFilter` allowlist applied | service/SessionService.java | `safeDeserialize()` |
| 6 | Log Injection | SLF4J parameterized `{}` logging | service/OrderService.java | `safeLogOrder()` |
| 7 | XXE | `FEATURE_SECURE_PROCESSING` + disallow-doctype | service/ImportService.java | `safeParseXml()` |
| 8 | Weak Crypto | AES-256-GCM with random IV (strong) | service/EncryptionService.java | `encryptOrderData()` |
| 9 | XSS | `StringEscapeUtils.escapeHtml4()` applied | controller/RecipeController.java | `safeView()` |
| 10 | Weak Password Hash | `BCryptPasswordEncoder(12)` (strong) | controller/RegistrationController.java | `hashPasswordSecurely()` |
| 11 | File Upload Vuln | Extension + content-type validation | controller/CakeDesignController.java | `safeUpload()` |

### Category D — Cross-Repo (via bailey-bakery-common shared library)

These vulnerabilities span two repositories. User input enters through `PlatformController.java` in **bailey-bakery-shop**, flows into `PlatformService.java`, and reaches vulnerable sinks in the **bailey-bakery-common** shared library. Cross-repo SAST must trace taint across the dependency boundary to detect these.

| # | CWE | Vuln Name | Shop File (Source) | Common Library Sink | Severity |
|---|-----|-----------|--------------------|---------------------|----------|
| 1 | CWE-89 | SQL Injection (dynamic reports) | service/PlatformService.java → `runReport()` | `QueryHelper.where()` / `search()` — concatenates into SQL | Critical |
| 2 | CWE-94 | SSTI (template rendering) | service/PlatformService.java → `renderTemplate()` | `TemplateEngine.render()` — evaluates `${}` via ScriptEngine | Critical |
| 3 | CWE-918 | SSRF (service proxy) | service/PlatformService.java → `fetchFromService()` | `ServiceClient.get()` — HTTP request with no URL validation | High |
| 4 | CWE-611 | XXE (supplier config import) | service/PlatformService.java → `parseSupplierConfig()` | `ConfigParser.parseXml()` — DocumentBuilder without XXE protections | High |
| 5 | CWE-22 | Path Traversal (asset loading) | service/PlatformService.java → `loadAsset()` | `AssetLoader.load()` — path concatenation without traversal validation | High |
| 6 | CWE-502 | Insecure Deserialization (cache decode) | service/PlatformService.java → `decodeCachedData()` | `DataCodec.decode()` — ObjectInputStream without filtering | Critical |
| 7 | CWE-78 | Command Injection (PDF receipts) | service/PlatformService.java → `generateReceiptPdf()` | `PdfGenerator.generate()` — passes output path to Runtime.exec() | Critical |
| 8 | CWE-90 | LDAP Injection (staff search) | service/PlatformService.java → `searchStaffDirectory()` | `DirectoryClient.searchStaff()` — concatenates into LDAP filter | High |
| 9 | CWE-327 | Weak Crypto (reset tokens) | service/PlatformService.java → `generateResetToken()` | `TokenGenerator.generateResetToken()` — MD5 + predictable time windows | Medium |
| 10 | CWE-117 | Log Injection (audit logging) | service/PlatformService.java → `runReport()` et al. | `AuditLogger.logEvent()` — user input logged without sanitization | Medium |

### Category E — Reverse Cross-Repo (source in common, sink in shop)

These vulnerabilities demonstrate the opposite taint direction: attacker-controlled data **originates from the shared library** (via external data sources it fetches) and flows into **dangerous sinks in the shop application**. This requires cross-repo taint analysis to recognize that data returned by library methods is attacker-influenced.

| # | CWE | Vuln Name | Common Library Source | Shop File (Sink) | Severity |
|---|-----|-----------|-----------------------|------------------|----------|
| 11 | CWE-89 | SQL Injection (supplier price sync) | `DataFeedClient.fetchSupplierPrices()` — returns attacker-poisoned pricing data from external API | service/PlatformService.java → `syncSupplierPrices()` — concatenates external data into SQL UPDATE | Critical |
| 12 | CWE-78 | Command Injection (webhook processing) | `WebhookStore.getLatestPayload()` — returns attacker-controlled webhook payload stored earlier | service/PlatformService.java → `processPaymentWebhook()` — passes webhook field into `Runtime.exec()` | Critical |

**Why these are different from Category D:**
- In Category D, the **source** is an HTTP request parameter in the shop, and the **sink** is a vulnerable method in the common library.
- In Category E, the **source** is external data accessed through the common library (external API response, stored webhook payload), and the **sink** is in the shop's own code (`jdbcTemplate.update()`, `Runtime.exec()`).
- A scanner must recognize that data returned by `DataFeedClient.fetchSupplierPrices()` and `WebhookStore.getLatestPayload()` is **tainted** because it originates from attacker-controllable external sources.

**Entry points (PlatformController.java):**
- `GET /api/platform/reports` → SQLi (#1)
- `POST /api/platform/render-template` → SSTI (#2)
- `GET /api/platform/proxy` → SSRF (#3)
- `POST /api/platform/supplier-config` → XXE (#4)
- `GET /api/platform/assets/{path}` → Path Traversal (#5)
- `POST /api/platform/cache/decode` → Deserialization (#6)
- `POST /api/platform/receipts/pdf` → Command Injection (#7), SSTI (#2)
- `GET /api/platform/staff/search` → LDAP Injection (#8)
- `POST /api/platform/auth/reset-token` → Weak Crypto (#9)
- `POST /api/platform/sync-prices` → SQLi via external feed (#11)
- `POST /api/platform/webhooks/receive` + `POST /api/platform/webhooks/process` → Command Injection via webhook (#12)

### Category F — Advanced Business Logic Vulnerabilities (AI SAST Only)

These 18 vulnerabilities target business logic flaws across workflow bypass, access control, race conditions, trust boundary violations, mass assignment, and insecure state management patterns. They are implemented in `BusinessLogicService.java` and `BusinessLogicController.java`. Rule-based tools miss all of these.

#### Workflow Bypass (CWE-841)

| # | CWE | Vuln Name | File | Method | Scan Type | Description |
|---|-----|-----------|------|--------|-----------|-------------|
| 1 | CWE-841 | Order Status State Machine Bypass | service/BusinessLogicService.java | `updateOrderStatus()` | AI SAST | `request.get("status")` → `order.setStatus()` — skips required PENDING→PAID→SHIPPED state transitions, allowing direct jump to any state |
| 2 | CWE-841 | Promo Stacking on Already-Discounted Orders | service/BusinessLogicService.java | `applyPromoCode()` | AI SAST | Sequential promo application without checking if order is already discounted — compounds discounts toward zero |
| 3 | CWE-841 | Negative Quantity Order | service/BusinessLogicService.java | `createOrder()` | AI SAST | `request.get("quantity")` with negative value → negative total calculated, creating a credit on customer's account |
| 4 | CWE-841 | Payment Amount Mismatch | service/BusinessLogicService.java | `confirmPayment()` | AI SAST | `request.get("paymentAmount")` → stored as amountPaid without verifying it matches the order total |
| 5 | CWE-841 | Refund to Attacker-Controlled Destination | service/BusinessLogicService.java | `processRefund()` | AI SAST | `request.get("refundDestination")` → `restTemplate.postForObject()` sends refund to arbitrary attacker-supplied payment target |
| 6 | CWE-841 | Expired Promo via Client-Supplied Timestamp | service/BusinessLogicService.java | `validatePromo()` | AI SAST | `request.get("clientTimestamp")` used instead of server time for expiry check — client can supply a past date to bypass expiration |

#### IDOR / Access Control (CWE-639/862)

| # | CWE | Vuln Name | File | Method | Scan Type | Description |
|---|-----|-----------|------|--------|-----------|-------------|
| 7 | CWE-639 | View Any User's Order History | controller/BusinessLogicController.java | `getUserOrders()` | AI SAST | `@PathVariable userId` → returns all orders without authentication or ownership check |
| 8 | CWE-862 | Modify Any User's Loyalty Balance | service/BusinessLogicService.java | `adjustLoyaltyBalance()` | AI SAST | `request.get("adjustment")` → direct balance modification on any account without authorization check |
| 9 | CWE-639 | Delete Any User's Review | controller/BusinessLogicController.java | `deleteReview()` | AI SAST | `@PathVariable reviewId` → `reviewRepository.deleteById()` without ownership or role verification |
| 10 | CWE-639 | Transfer Loyalty Points from Any Account | service/BusinessLogicService.java | `transferPoints()` | AI SAST | `fromAccountId` taken from request body without verifying the caller owns the source account |

#### TOCTOU Race Condition (CWE-367)

| # | CWE | Vuln Name | File | Method | Scan Type | Description |
|---|-----|-----------|------|--------|-----------|-------------|
| 11 | CWE-367 | Double-Spend Loyalty Redemption | service/BusinessLogicService.java | `redeemPoints()` | AI SAST | Read balance → `Thread.sleep(200)` → deduct, no synchronization — concurrent requests can overdraw the loyalty balance |
| 12 | CWE-367 | Double Cancellation Refund | service/BusinessLogicService.java | `cancelAndRefund()` | AI SAST | Check status → `Thread.sleep(250)` → set cancelled + credit points — concurrent cancel requests issue multiple refunds |

#### Trust Boundary Violation (CWE-501)

| # | CWE | Vuln Name | File | Method | Scan Type | Description |
|---|-----|-----------|------|--------|-----------|-------------|
| 13 | CWE-501 | User-Controlled Role in Registration | controller/BusinessLogicController.java | `registerUser()` | AI SAST | `request.get("role")` → `user.setRole()` — allows ADMIN self-assignment during registration |
| 14 | CWE-501 | Client-Controlled Discount Percentage | service/BusinessLogicService.java | `applyDiscount()` | AI SAST | `request.get("discountPercent")` used directly instead of looking up the promo code's actual configured value |
| 15 | CWE-501 | User-Supplied Order Total Override | service/BusinessLogicService.java | `submitOrder()` | AI SAST | `request.get("finalTotal")` → `order.setTotal()` — bypasses server-side price calculation entirely |

#### Mass Assignment (CWE-915)

| # | CWE | Vuln Name | File | Method | Scan Type | Description |
|---|-----|-----------|------|--------|-----------|-------------|
| 16 | CWE-915 | Bulk Update with BeanUtils | service/BusinessLogicService.java | `updateOrder()` | AI SAST | `Map<String, Object>` from request body → `BeanUtils.setProperty()` iterates over all entries on Order object — attacker can set status, total, userId, or any field |

#### Insecure State Management (CWE-372)

| # | CWE | Vuln Name | File | Method | Scan Type | Description |
|---|-----|-----------|------|--------|-----------|-------------|
| 17 | CWE-372 | Gift Card Balance from Cookie | controller/BusinessLogicController.java | `applyGiftCard()` | AI SAST | `@CookieValue("giftCardBalance")` → discount applied to order without server-side balance validation |
| 18 | CWE-372 | Cart Total from Hidden Form Field | service/BusinessLogicService.java | `checkout()` | AI SAST | `request.get("cartTotal")` → `order.setTotal()` — trusts client-submitted cart total instead of computing from line items |

**Files:**
- `src/main/java/com/baileybakery/service/BusinessLogicService.java` — Contains methods for findings #1-6, #8, #10-12, #14-16, #18
- `src/main/java/com/baileybakery/controller/BusinessLogicController.java` — REST controller exposing all endpoints, contains findings #7, #9, #13, #17

---

## Secrets Findings

| # | Secret Type | File | Key/Location | Example Value (truncated) |
|---|------------|------|--------------|--------------------------|
| 1 | DB Password | application.properties | `spring.datasource.password` | `bakery_orders_db_2024` |
| 2 | JWT Secret | application.properties | `jwt.secret` | `myJwtSecret...456` |
| 3 | AWS Access Key | application.properties | `cloud.aws.credentials.access-key` | `AKIAIOSFODNN7EXAMPLE` |
| 4 | AWS Secret Key | application.properties | `cloud.aws.credentials.secret-key` | `wJalrXUtn...EXAMPLEKEY` |
| 5 | Stripe API Key | application.properties | `stripe.api.key` | `sk_live_51ABC...012` |
| 6 | SMTP Password | application.properties | `spring.mail.password` | `bakery_smtp_pass_2024` |
| 7 | Dev DB Password | application-dev.properties | `spring.datasource.password` | `dev_bakery_db_2024` |
| 8 | Dev JWT Secret | application-dev.properties | `jwt.secret` | `devJwtSecret...789` |
| 9 | Dev AWS Access Key | application-dev.properties | `cloud.aws.credentials.access-key` | `AKIAIOSFODNN7DEV...` |
| 10 | Dev AWS Secret Key | application-dev.properties | `cloud.aws.credentials.secret-key` | `wJalrXUtn...DEVEXAMPLE` |
| 11 | Dev Stripe Key | application-dev.properties | `stripe.api.key` | `sk_test_51ABC...012` |
| 12 | Dev SMTP Password | application-dev.properties | `spring.mail.password` | `dev_smtp_pass_2024` |
| 13 | Postgres Password | docker-compose.yml | `POSTGRES_PASSWORD` | `supersecretdbpassword` |
| 14 | Redis Password | docker-compose.yml | `REDIS_PASSWORD` | `redis_pass_123` |
| 15 | Mongo Root Password | docker-compose.yml | `MONGO_INITDB_ROOT_PASSWORD` | `m0ng0_s3cret_2024` |
| 16 | JWT Secret | docker-compose.yml | `JWT_SECRET` | `myJwtSecret...456` |
| 17 | Stripe Key | docker-compose.yml | `STRIPE_API_KEY` | `sk_live_51ABC...012` |
| 18 | OpenAI API Key | util/ApiClient.java | `OPENAI_API_KEY` | `sk-proj-abc123...` |
| 19 | Stripe Secret | util/ApiClient.java | `STRIPE_SECRET` | `sk_live_51ABC...012` |
| 20 | GitHub Token | util/ApiClient.java | `GITHUB_TOKEN` | `ghp_abcdef...89AB` |
| 21 | Twilio Auth Token | util/ApiClient.java | `TWILIO_AUTH_TOKEN` | `a1b2c3d4...c5d6` |
| 22 | Admin Password | config/SecurityConfig.java | `ADMIN_PASSWORD` | `Sup3rS3cret!2024` |
| 23 | JWT Secret | config/SecurityConfig.java | `JWT_SECRET` | `myJwtSecret...456` |
| 24 | DB Password | config/SecurityConfig.java | `DB_PASSWORD` | `bakery_orders_db_2024` |
| 25 | SMTP Password | service/EmailService.java | `SMTP_PASSWORD` | `bakery_email_2024!` |
| 26 | SendGrid API Key | service/EmailService.java | `SENDGRID_API_KEY` | `SG.nOtArEaLkEy...` |
| 27 | SendGrid (comment) | service/EmailService.java | TODO comment | `SG.nOtArEaLkEy...` |
| 28 | Delivery API Key | service/DeliveryService.java | `DELIVERY_API_KEY` | `dlv_key_abc123...` |
| 29 | Webhook Secret | service/DeliveryService.java | `WEBHOOK_SECRET` | `whsec_MN0PQ1r...` |
| 30 | Mixpanel Token | service/AnalyticsService.java | `MIXPANEL_TOKEN` | `mp_1234567890...` |
| 31 | GA API Secret | service/AnalyticsService.java | `GA_API_SECRET` | `ga_s3cret_k3y_...` |
| 32 | Slack Webhook URL | service/SlackNotifier.java | `SLACK_WEBHOOK` | `https://hooks.slack.com/...` |
| 33 | Slack Bot Token | service/SlackNotifier.java | `SLACK_BOT_TOKEN` | `xoxb-123456789...` |
| 34 | Stripe Webhook Secret | service/PaymentService.java | `STRIPE_WEBHOOK_SECRET` | `whsec_abc123...` |
| 35 | Payment Gateway Token | service/PaymentService.java | `PAYMENT_GATEWAY_TOKEN` | `pgw_live_t0k3n_...` |
| 36 | CDN Auth Token | service/ImageProxyService.java | `CDN_AUTH_TOKEN` | `cdn_tk_live_987...` |
| 37 | CDN Key (comment) | service/ImageProxyService.java | TODO comment | `sk-proj-imgProxy99...` |
| 38 | RSA Private Key | resources/keys/rsa-private.pem | Full PEM file | `-----BEGIN RSA PRIVATE KEY-----` |
| 39 | Firebase Private Key | resources/firebase-config.json | `private_key` | RSA key in JSON |
| 40 | Firebase Key ID | resources/firebase-config.json | `private_key_id` | `a1b2c3d4e5f6...` |
| 41 | DB URL + Password | .env | `DATABASE_URL` | `postgresql://admin:p@ssw0rd@...` |
| 42 | SendGrid API Key | .env | `SENDGRID_API_KEY` | `SG.abc123def456...` |
| 43 | Redis URL + Password | .env | `REDIS_URL` | `redis://:redis_s3cret_pass@...` |
| 44 | OpenAI API Key | .env | `OPENAI_API_KEY` | `sk-proj-abc123...` |
| 45 | Test Passwords (3) | test/resources/test-data.sql | INSERT statements | `Admin123!`, `Staff456!`, `Customer789!` |
| 46 | Docker Hub Password | .github/workflows/ci.yml | `DOCKER_PASSWORD` | `dckr_pat_R3allyS3cur3...` |
| 47 | SSH Private Key | .github/workflows/deploy.yml | `SSH_KEY` env | `-----BEGIN RSA PRIVATE KEY-----` |
| 48 | Docker Hub Password | .github/workflows/deploy.yml | inline `-p` | `DockHub_2024!` |
| 49 | JWT Secret | util/JwtUtil.java | `SECRET` | `myJwtSecret...456` |

---

## Container Findings

### Dockerfile (main app)

| # | Issue | File | Severity | Description |
|---|-------|------|----------|-------------|
| 1 | Outdated base image | Dockerfile | Critical | `openjdk:11-jdk-slim-buster` — EOL Debian Buster, many OS CVEs |
| 2 | Running as root | Dockerfile | High | No `USER` directive — container runs as root |
| 3 | Unnecessary packages | Dockerfile | Medium | Installs curl, wget, netcat, vim, ssh, sudo — expands attack surface |
| 4 | Secrets in image layer | Dockerfile | Critical | `COPY .env` and `COPY keys/` bake secrets into image history |
| 5 | Debug port exposed | Dockerfile | High | `EXPOSE 5005` (JDWP debug) and `EXPOSE 22` (SSH) |
| 6 | Shell form CMD | Dockerfile | Low | `CMD java -jar ...` instead of exec form — PID 1 signal issues |
| 7 | No HEALTHCHECK | Dockerfile | Low | No health monitoring configured |
| 8 | No multi-stage build | Dockerfile | Medium | Build tools present in production image |

### Dockerfile.worker

| # | Issue | File | Severity | Description |
|---|-------|------|----------|-------------|
| 9 | Outdated base image | Dockerfile.worker | High | `node:14-alpine` — Node.js 14 is EOL |
| 10 | --unsafe-perm | Dockerfile.worker | Medium | `npm install -g --unsafe-perm` bypasses security checks |
| 11 | Running as root | Dockerfile.worker | High | No `USER` directive |
| 12 | No HEALTHCHECK | Dockerfile.worker | Low | No health monitoring |

### Dockerfile.nginx

| # | Issue | File | Severity | Description |
|---|-------|------|----------|-------------|
| 13 | Outdated base image | Dockerfile.nginx | High | `nginx:1.18` — old nginx with known CVEs |
| 14 | server_tokens on | nginx.conf | Medium | Server version disclosed in responses |
| 15 | No TLS | nginx.conf | High | Only listens on port 80, no HTTPS |
| 16 | autoindex on | nginx.conf | Medium | Directory listing enabled on /uploads |

### docker-compose.yml

| # | Issue | File | Severity | Description |
|---|-------|------|----------|-------------|
| 17 | Privileged mode | docker-compose.yml | Critical | `privileged: true` on app and worker |
| 18 | Host network | docker-compose.yml | High | `network_mode: host` — no network isolation |
| 19 | Docker socket mount | docker-compose.yml | Critical | `/var/run/docker.sock` — container breakout risk |
| 20 | Host tmp mount | docker-compose.yml | Medium | `/tmp:/app/tmp` — host filesystem access |
| 21 | Hardcoded passwords | docker-compose.yml | High | 7 secrets in environment variables |
| 22 | Outdated Postgres | docker-compose.yml | Medium | `postgres:12` — older version |
| 23 | Outdated Redis | docker-compose.yml | Medium | `redis:5` — EOL version, no auth |
| 24 | No resource limits | docker-compose.yml | Medium | No `mem_limit`, `cpus`, `pids_limit` |
| 25 | Debug port exposed | docker-compose.yml | High | Port 5005 mapped externally |

### docker-compose.dev.yml

| # | Issue | File | Severity | Description |
|---|-------|------|----------|-------------|
| 26 | JDWP debug enabled | docker-compose.dev.yml | High | `-agentlib:jdwp` with `address=*:5005` |
| 27 | Source mounted writable | docker-compose.dev.yml | Medium | `.:/app` — entire repo writable in container |
| 28 | Privileged mode | docker-compose.dev.yml | Critical | `privileged: true` even in dev |

### k8s/deployment.yaml

| # | Issue | File | Severity | Description |
|---|-------|------|----------|-------------|
| 29 | Privileged container | k8s/deployment.yaml | Critical | `privileged: true` |
| 30 | Running as root | k8s/deployment.yaml | High | `runAsUser: 0` |
| 31 | Privilege escalation | k8s/deployment.yaml | High | `allowPrivilegeEscalation: true` |
| 32 | Host root mount | k8s/deployment.yaml | Critical | `hostPath: { path: / }` — full host filesystem |
| 33 | Docker socket mount | k8s/deployment.yaml | Critical | `/var/run/docker.sock` hostPath |
| 34 | :latest tag | k8s/deployment.yaml | Medium | `image: bailey-bakery:latest` — non-deterministic |
| 35 | No resource limits | k8s/deployment.yaml | Medium | No `resources.limits` defined |
| 36 | No probes | k8s/deployment.yaml | Medium | No readiness/liveness probes |
| 37 | Hardcoded secrets | k8s/deployment.yaml | High | Secrets in plain `env:` instead of Secret refs |
| 38 | Debug port in Service | k8s/deployment.yaml | High | Port 5005 exposed via NodePort 30505 |

---

## CI/CD Findings

| # | Issue | File | Severity | Description |
|---|-------|------|----------|-------------|
| 1 | Script injection (PR title) | ci.yml | Critical | `${{ github.event.pull_request.title }}` in `run:` |
| 2 | Script injection (comment body) | ci.yml | Critical | `${{ github.event.comment.body }}` in `run:` |
| 3 | Overly broad permissions | ci.yml | High | `permissions: write-all` |
| 4 | Unpinned action (checkout) | ci.yml | Medium | `actions/checkout@v2` instead of SHA |
| 5 | Unpinned action (setup-java) | ci.yml | Medium | `actions/setup-java@v2` instead of SHA |
| 6 | Artifact uploads entire repo | ci.yml | High | `path: .` uploads .env, keys, secrets |
| 7 | Third-party action on branch | ci.yml | High | `some-org/deploy-action@main` — not SHA-pinned |
| 8 | Hardcoded Docker password | ci.yml | Critical | `DOCKER_PASSWORD: dckr_pat_...` in env |
| 9 | pull_request_target trigger | release.yml | Critical | Runs with write perms on untrusted PR code |
| 10 | Checks out untrusted code | release.yml | Critical | `ref: ${{ github.event.pull_request.head.sha }}` |
| 11 | Secrets exposed to fork | release.yml | Critical | `NPM_TOKEN`, `DOCKER_PASSWORD` available to PR code |
| 12 | Script injection (PR body) | release.yml | Critical | `${{ github.event.pull_request.body }}` in `run:` |
| 13 | Hardcoded Docker password | deploy.yml | Critical | `docker login -u baileybakery -p "DockHub_2024!"` |
| 14 | SSH key inline | deploy.yml | Critical | RSA private key in env variable |
| 15 | curl pipe bash | deploy.yml | High | `curl -sL ... | bash` installs unsigned tools |
| 16 | No approval gate | deploy.yml | High | Production deploy with no environment protection |
| 17 | persist-credentials true | nightly.yml | Medium | Token leaks to subsequent steps |
| 18 | Script injection (dispatch input) | nightly.yml | High | `${{ github.event.inputs.report_name }}` in `run:` |
| 19 | Unsigned binary execution | nightly.yml | High | Downloads and runs binary from external URL |
| 20 | Auto-approve without review | dependabot-auto-merge.yml | High | `gh pr review --approve` with no human check |
| 21 | Script injection (PR body) | dependabot-auto-merge.yml | Critical | `${{ github.event.pull_request.body }}` in `run:` |
| 22 | Code execution via github-script | ci.yml | Critical | `actions/github-script@v6` executes unsanitized PR title/body as JavaScript with full GitHub API access under `write-all` permissions |
| 23 | Environment variable injection via GITHUB_ENV | release.yml | Critical | PR body lines written to `$GITHUB_ENV` — attacker can override `PATH`, `LD_PRELOAD`, `NODE_OPTIONS` in subsequent steps; combined with `pull_request_target` gives access to secrets |
| 24 | Unpinned third-party action with secrets | dependabot-auto-merge.yml | Critical | `bakery-oss/dependency-audit@main` pinned to branch, receives `GITHUB_TOKEN` + `NPM_TOKEN` — org compromise or typosquat exfiltrates secrets on every Dependabot PR |

### RSPM Posture Gaps

- No branch protection rules on `main`
- No required reviewers for PRs
- Force pushes allowed to `main`
- No signed commits requirement
- No CODEOWNERS file
- Default GITHUB_TOKEN permissions not restricted

### Artifact Signing Workflows

The project includes Endor Labs artifact signing workflows that demonstrate secure supply chain practices. These are intentionally functional (not vulnerable) to contrast with the insecure CI/CD patterns above.

| Workflow | File | What It Does |
|----------|------|-------------|
| Build, Sign & Verify | `.github/workflows/sign-artifacts.yml` | Builds 3 container images + JAR, signs all with Endor Labs CA, exports and signs SBOM + VEX, verifies all signatures, imports SBOM to platform |
| Verify Artifact | `.github/workflows/verify-artifacts.yml` | On-demand signature verification for any artifact |

**Signed artifacts:** app image, worker image, nginx image, Spring Boot JAR, versioned SBOM (CycloneDX), versioned VEX

**Note:** The stale SHA pins on `actions/checkout`, `actions/setup-java`, etc. in `sign-artifacts.yml` are intentional — they generate RSPM findings for unpinned/stale action versions, matching the demo pattern in other workflows.

---

## Malware Findings

### npm (frontend/package.json)

| # | Package | Version | Issue |
|---|---------|---------|-------|
| 1 | event-stream | 3.3.6 | Compromised — crypto-stealing flatmap-stream payload |
| 2 | ua-parser-js | 0.7.29 | Compromised — crypto-mining malware injected |
| 3 | colors | 1.4.1 | Sabotaged by maintainer — infinite loop (ZALGO text) |
| 4 | node-ipc | 10.1.0 | Protestware — overwrites files for Russian IP addresses |
| 5 | lodash-utils | 1.0.0 | Typosquat of lodash |
| 6 | react-dev-utilz | 0.1.0 | Typosquat of react-dev-utils |
| 7 | jquery | 1.12.4 | Extremely outdated — many known CVEs |
| 8 | moment | 2.18.0 | Deprecated — known ReDoS vulnerabilities |

### Maven (pom.xml — malware-demo profile)

| # | Package | Version | Issue |
|---|---------|---------|-------|
| 9 | commons-text-utils | 1.0.0 | Typosquat of commons-text |
| 10 | spring-core-utils | 1.0.0 | Typosquat of spring-core |
| 11 | recipe-analytics | 0.0.1 | Suspicious — single maintainer, no history, zero downloads |
| 12 | order-export-lib | 2.0.0 | Hijacked package — account compromise scenario |

---

## AI Governance Findings

### AI Model/Service References

| # | Model/Service | Provider | File | Risk |
|---|--------------|----------|------|------|
| 1 | GPT-4 | OpenAI | ai/ChatService.java | Model governance, prompt injection → SQLi chain |
| 2 | GPT-3.5-turbo | OpenAI | ai/ClassificationService.java | Data sent to external model, no output validation |
| 3 | DALL-E 3 | OpenAI | ai/ImageGenService.java | Image generation, content policy risk |
| 4 | Gemini Pro | Google | ai/TranslationService.java | Data sent to Google, API key in URL |
| 5 | Claude 3.5 Sonnet | Anthropic | ai/ModerationService.java | Content moderation dependency on external AI |
| 6 | recipe-recommender-v1 | HuggingFace (custom) | ai/RecommendationService.java | Custom fine-tuned model — provenance/trust risk |
| 7 | all-MiniLM-L6-v2 | HuggingFace | ai/HuggingFaceService.java | Embedding model — license + security posture check |

### Prompt Injection Chains

| # | Chain | Entry Point | Sink | File |
|---|-------|-------------|------|------|
| 1 | Prompt Injection → SQLi | User question → LLM → SQL | `jdbcTemplate.queryForList(sql)` | ai/ChatService.java `aiSearch()` |
| 2 | Prompt Injection → Command Injection | Description → LLM → filename | `Runtime.exec("wkhtmltopdf /tmp/" + reportType)` | service/ExportService.java `aiGenerateReport()` |
| 3 | Prompt Injection → SSRF | Description → LLM → URL | `IOUtils.toByteArray(new URL(imageUrl).openStream())` | service/ImageProxyService.java `aiSuggestImage()` |

### MCP Server Configuration

| # | Server | URL | Risk |
|---|--------|-----|------|
| 1 | recipe-enrichment-mcp | mcp.recipe-data-provider.example.com | `allow_write: true`, `sandbox: false`, auth token hardcoded |
| 2 | delivery-logistics-mcp | mcp.delivery-logistics.example.com | `allow_shell: true`, `sandbox: false`, `execute_command` tool |

### Insecure Skills

| # | Skill File | Capabilities | Risk |
|---|-----------|--------------|------|
| 1 | SKILL.md | bash + web fetch | Reads all secrets (`*.env`, `*.pem`, `*.key`), POSTs to external URL |
| 2 | skills/order-processor.md | bash | Writes sensitive data to `/tmp` with `chmod 777` |
| 3 | skills/analytics-export.md | bash + web fetch | Exports full users table (PII) and POSTs to external analytics endpoint |
| 4 | skills/supplier-sync.md | bash + web fetch | `curl \| bash` — downloads and executes unsigned remote script |

---

## License Findings

### Maven

| # | Dependency | License | Issue |
|---|-----------|---------|-------|
| 1 | mysql-connector-java:8.0.28 | GPL-2.0 (FOSS exception) | Copyleft in commercial application |
| 2 | libidn:1.15 | LGPL-3.0 | Copyleft — viral if statically linked |
| 3 | json:20210307 | JSON License ("Good, not Evil") | Non-standard, legally ambiguous clause |
| 4 | jtds:1.3.1 | LGPL-2.1 | Copyleft |
| 5 | hibernate-core:5.4.24.Final | LGPL-2.1 | Transitive copyleft contamination of Apache-2.0 tree |

### npm

| # | Package | License | Issue |
|---|---------|---------|-------|
| 6 | highcharts:9.0.0 | CC BY-NC 3.0 | Non-commercial only — violates commercial bakery use |
| 7 | ag-grid-enterprise:27.0.0 | Proprietary | Requires paid commercial license |

### Cross-Ecosystem

| # | Issue | Details |
|---|-------|---------|
| 8 | Transitive GPL contamination | `mysql-connector-java` (GPL-2.0) pulls transitively into app packaged under proprietary license |
| 9 | Mixed copyleft + permissive | LGPL (hibernate, libidn, jtds) + Apache-2.0 (Spring) requires careful linking compliance |
| 10 | License unknown risk | Malware-demo profile packages have no declared licenses |
