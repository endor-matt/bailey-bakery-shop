# Bailey Bakery Shop — Intentionally Vulnerable Demo Application

## What This Is

An intentionally vulnerable Java 17 / Spring Boot 3.x web application designed to showcase the full breadth of Endor Labs' AURI platform scanning capabilities. Used by Endor Labs SAs for customer demos.

## How To Build This

The full specification is split into phased build documents in the `spec/` directory. **Work through them in order.** Each phase produces a compilable increment.

### Build Phases

| Phase | File | What To Build | Verify With |
|-------|------|---------------|-------------|
| 0 | `spec/phase-0-scaffold.md` | pom.xml, models, main class, application.properties, base config | `mvn compile` |
| 1 | `spec/phase-1-sca.md` | Wire SCA dependencies to reachable/unreachable code paths | `mvn compile` |
| 2 | `spec/phase-2-sast.md` | All controllers, services, interceptors — vuln patterns + FP baits | `mvn compile` |
| 3 | `spec/phase-3-secrets.md` | Hardcoded secrets across 15+ file locations | `grep -r "sk_live\|AKIA\|ghp_" .` |
| 4 | `spec/phase-4-containers.md` | Dockerfiles, docker-compose, k8s manifests | `docker build .` |
| 5 | `spec/phase-5-malware.md` | frontend/package.json with suspicious deps, pom.xml additions | Review manually |
| 6 | `spec/phase-6-cicd.md` | 5 GitHub Actions workflow files + RSPM gaps | Review manually |
| 7 | `spec/phase-7-ai-governance.md` | AI service classes, MCP config, SKILL.md files | `mvn compile` |
| 7b | (inline) | BusinessLogicService + BusinessLogicController — 18 business logic vulns (CWE-841, CWE-367, CWE-639, CWE-862, CWE-501, CWE-915, CWE-372) | `mvn compile` |
| 8 | `spec/phase-8-licenses.md` | License-problematic dependencies in pom.xml | `mvn dependency:tree` |
| 9 | `spec/phase-9-answer-key.md` | Generate ANSWER_KEY.md mapping every vuln | Review manually |

### Workflow Per Phase

```
1. Read the phase spec:  /read spec/phase-N-xxx.md
2. Implement everything described in the spec
3. Verify the app still compiles: mvn compile
4. Move to the next phase
```

## Polyrepo Architecture

This project is part of a two-repo setup for demonstrating cross-repo vulnerability detection:

- **bailey-bakery-shop** (this repo) — the main application with controllers and services
- **[bailey-bakery-common](https://github.com/endor-matt/bailey-bakery-common)** — shared utility library (`com.baileybakery.common.*`)

The shared library is consumed as a Maven dependency (`com.baileybakery:bailey-bakery-common:1.0.0`) via GitHub Packages. `PlatformController` and `PlatformService` wire user input through to vulnerable sinks in the common library (SQLi, SSTI, SSRF, XXE, path traversal, deserialization, command injection, LDAP injection, weak crypto, log injection). This creates 10 cross-repo SAST findings that require taint analysis across the dependency boundary.

## Key Rules

- **Java 17** — required for Tier 1 AI SAST CodeAPI support
- **Every vulnerability must be REALISTIC** — no `// THIS IS VULNERABLE` comments in source code
- **The app must compile and run** at every phase — `mvn spring-boot:run`
- **Package:** `com.baileybakery`
- **README.md should read like a real project** — no mention of intentional vulnerabilities
- **ANSWER_KEY.md is a separate file** that maps every vuln to file, line, CWE, scan type

## Artifact Signing

The project includes Endor Labs artifact signing workflows (`.github/workflows/sign-artifacts.yml` and `verify-artifacts.yml`) that build, sign, and verify container images, JARs, SBOMs, and VEX documents. These are functional workflows that demonstrate secure supply chain practices. The stale SHA pins on actions are intentional for RSPM demo findings.

**Requires:** `ENDOR_NAMESPACE` and `COMMON_LIB_PAT` as repository secrets. Trigger via `gh workflow run sign-artifacts.yml` or push a `v*` tag.

**Local demo:** `scripts/sign-artifacts.sh` — sign and verify artifacts locally with `endorctl`.

## Expected Findings

| Scan Module | Expected Count | Key Categories |
|-------------|---------------|----------------|
| SCA | 33 dependencies (15 reachable, 12 unreachable, 5 transitive, 1 cross-repo) | CVE-based, reachability analysis |
| AI SAST — Traditional | 35 | CWE-79, 89, 78, 22, 918, 611, 502, 798, 601, 90, 117, 91, 113, 377, 434, 209, 319, 94, 614, 521 |
| AI SAST — Business Logic | 29+18 = 47 | CWE-639, 862, 362, 915, 345, 532, 327, 352, 20, 269, 640, 307, 598, 384, 693, 614, 521, 841, 367, 501, 372 |
| AI SAST — Business Logic (New) | 18 | CWE-841, CWE-367, CWE-639, CWE-862, CWE-501, CWE-915, CWE-372 — workflow bypass, TOCTOU race conditions, IDOR, trust boundary violations, mass assignment, insecure state management |
| AI SAST — Cross-Repo | 12 (10 shop-to-common + 2 common-to-shop) | Cross-repo taint flow |
| AI SAST — FP Baits | 11 | Intentional false positives for AI FP reduction demo |
| Secrets | 49 across 16 files | CWE-798, CWE-312 |
| Container | 30+ | Dockerfile misconfigs, k8s misconfigs, compose misconfigs |
| Malware | 12 | Supply chain — typosquats, compromised, sabotaged |
| CI/CD | 24 | Script injection, unpinned actions, env injection, credential exposure, RSPM |
| AI Governance | 16 | 7 model refs, 3 prompt injection chains, 2 MCP servers, 4 skills |
| License | 10 | Copyleft, non-commercial, non-standard, proprietary |
| **TOTAL** | **~308+** | **All Endor Labs scan modules covered** |

## Reference Docs

- https://docs.api.endorlabs.com/scan/sca/
- https://docs.api.endorlabs.com/scan/sast/
- https://docs.api.endorlabs.com/scan/secrets/
- https://docs.api.endorlabs.com/scan/containers/
- https://docs.api.endorlabs.com/scan/containers/artifact-signing/
- https://docs.api.endorlabs.com/scan/malware/
- https://docs.api.endorlabs.com/scan/ai-models/
- https://docs.api.endorlabs.com/scan/oss-licenses/
- https://docs.api.endorlabs.com/scan/rspm/
