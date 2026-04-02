# Phase 8: License Compliance

## Task
Add dependencies with problematic licenses to `pom.xml` and `frontend/package.json`. Target: **8-12 license compliance findings**.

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


## Dependencies To Add

### Maven (`pom.xml`) — GPL/AGPL/Problematic

| Dependency | License | Issue |
|-----------|---------|-------|
| `mysql:mysql-connector-java:8.0.28` | GPL-2.0 with FOSS exception | GPL copyleft in commercial app |
| `org.mongodb:mongo-java-driver:3.12.10` | Apache-2.0 | Safe — include as a contrast |
| `org.gnu.inet:libidn:1.15` | LGPL-3.0 | LGPL copyleft (weaker, but still viral if statically linked) |
| `com.sleepycat:je:18.3.12` | AGPL-3.0 | AGPL — network copyleft trigger, strongest viral license |
| `org.json:json:20210307` | JSON License ("shall be used for Good, not Evil") | Non-standard license — legal ambiguity |
| `com.github.some-author:utility-lib:1.0.0` | No license declared | Unknown legal risk — no license = all rights reserved by default |
| `net.sourceforge.jtds:jtds:1.3.1` | LGPL-2.1 | LGPL copyleft |
| `com.sleepycat:je:7.5.11` | Apache-2.0 (older version) → AGPL (newer) | License change between versions — trap |

### npm (`frontend/package.json`) additions

| Package | License | Issue |
|---------|---------|-------|
| `highcharts@9.0.0` | CC BY-NC 3.0 (non-commercial) | Non-commercial use only — violates commercial bakery use |
| `react-pdf@5.0.0` | MIT | Safe — include as contrast |
| `ag-grid-enterprise@27.0.0` | Commercial (proprietary) | Requires paid license |

### Transitive License Contamination
Include a dependency that is itself Apache-2.0 licensed but transitively pulls in a GPL-3.0 library deep in its dependency tree. This shows hidden license risk.

Example: A Spring Boot starter that transitively depends on a GPL-licensed XML parser or crypto library.

## Verify
```bash
mvn dependency:tree | grep -i "gpl\|agpl\|lgpl"
# Should show multiple copyleft dependencies
```
