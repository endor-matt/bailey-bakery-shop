# Phase 1: SCA Dependencies + Reachability Code

## Task
Add all vulnerable dependencies to `pom.xml` and write the minimal code that makes some of them reachable (calls their vulnerable functions) while others remain unreachable. This is the core of the "92% noise reduction" demo story.

## What To Do

1. Add all dependencies below to `pom.xml`
2. For **Group A (Reachable)** — write or modify Java code so the vulnerable code path is actually called
3. For **Group B (Not Reachable)** — the dependency is present but only safe utility methods are used
4. For **Group C (Transitive)** — just add the parent dependency; transitive vulns come automatically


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


## Implementation Notes

- For reachable dependencies: create thin wrapper classes in `com.baileybakery.util` or `com.baileybakery.service` that call the vulnerable methods. These will get fleshed out with full controller wiring in Phase 2.
- For unreachable dependencies: add 1-2 lines of code using safe methods (e.g., `Guava.ImmutableList.of()`) so the dependency isn't flagged as unused.
- Use specific old versions as listed — don't let Maven resolve to latest.

## Verify
```bash
mvn compile
mvn dependency:tree | wc -l  # Should show 100+ transitive dependencies
```
