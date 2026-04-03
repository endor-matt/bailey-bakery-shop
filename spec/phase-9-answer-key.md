# Phase 9: Generate ANSWER_KEY.md

## Task
Create `ANSWER_KEY.md` that maps **every intentional vulnerability** to its file, CWE, severity, which Endor Labs scan module detects it, and (for SCA) whether it's reachable.

## Format

Use this table structure:

```markdown
# Bailey Bakery Shop — Vulnerability Answer Key

**Classification:** INTERNAL USE ONLY — Do not share with customers.
**Total Intentional Vulnerabilities:** [count]

## Summary by Scan Module

| Scan Module | Finding Count | CWE Categories |
|-------------|--------------|----------------|
| SCA | X | CVE-based |
| AI SAST | X | CWE-79, CWE-89, ... |
| Secrets | X | CWE-798, CWE-312 |
| Container | X | Dockerfile misconfigs |
| Malware | X | Supply chain |
| CI/CD | X | CWE-78 (script injection), misconfigs |
| AI Governance | X | Model risk, skill risk |
| License | X | Copyleft, missing, conflicts |

## SCA Findings (Reachability)

| # | Dependency | Version | CVE(s) | Reachable? | File That Makes It Reachable | Notes |
|---|-----------|---------|--------|------------|------------------------------|-------|
| 1 | jackson-databind | 2.9.8 | CVE-2019-12384 | YES | config/JacksonConfig.java | enableDefaultTyping() called |
| 2 | log4j-core | 2.14.1 | CVE-2021-44228 | YES | (multiple) | User input logged directly |
| ... | ... | ... | ... | ... | ... | ... |
| 16 | guava | 19.0 | CVE-... | NO | — | Only ImmutableList.of() used |
| ... | ... | ... | ... | ... | ... | ... |

## AI SAST Findings

| # | CWE | Vuln Name | File | Method/Line | Category | Rule-Based Tool Finds? |
|---|-----|-----------|------|-------------|----------|----------------------|
| 1 | CWE-89 | SQL Injection (search) | MenuController.java | search() | Traditional | Yes |
| 2 | CWE-89 | SQL Injection (order filter) | OrderController.java | getOrders() | Traditional | Yes |
| ... | ... | ... | ... | ... | ... | ... |
| 20 | CWE-639 | IDOR — Recipe Access | RecipeController.java | getRecipe() | Business Logic | **NO** |
| 21 | CWE-362 | Race Condition — Points | LoyaltyTransferService.java | transferPoints() | Business Logic | **NO** |
| ... | ... | ... | ... | ... | ... | ... |

## AI SAST False Positive Baits

| # | What It Looks Like | Why It's Safe | File | Method |
|---|--------------------|---------------|------|--------|
| 1 | SQL Injection | Parameterized query with ? | RecipeRepository | findByCategory() |
| 2 | Command Injection | Hardcoded command, no user input | SystemService | getSystemInfo() |
| ... | ... | ... | ... | ... |

## Secrets Findings

| # | Secret Type | File | Line/Key | Example Value (truncated) |
|---|------------|------|----------|--------------------------|
| 1 | AWS Access Key | application.properties | cloud.aws.credentials.access-key | AKIA...EXAMPLE |
| 2 | JWT Secret | application.properties | jwt.secret | myJwt...456 |
| ... | ... | ... | ... | ... |

## Container Findings

| # | Issue | File | Severity | Description |
|---|-------|------|----------|-------------|
| 1 | Outdated base image | Dockerfile | High | openjdk:11-jdk-slim-buster — EOL, many CVEs |
| 2 | Running as root | Dockerfile | High | No USER directive |
| ... | ... | ... | ... | ... |

## CI/CD Findings

| # | Issue | File | Severity | Description |
|---|-------|------|----------|-------------|
| 1 | Script injection (PR title) | ci.yml | Critical | github.event.pull_request.title in run: |
| 2 | Script injection (comment) | ci.yml | Critical | github.event.comment.body in run: |
| 3 | Code execution via github-script | ci.yml | Critical | Unsanitized PR title/body executed as JS with write-all API access |
| 4 | GITHUB_ENV injection | release.yml | Critical | PR body lines written to $GITHUB_ENV — overrides PATH, LD_PRELOAD, NODE_OPTIONS |
| 5 | Unpinned 3rd-party action with secrets | dependabot-auto-merge.yml | Critical | bakery-oss/dependency-audit@main receives GITHUB_TOKEN + NPM_TOKEN |
| ... | ... | ... | ... | ... |

## Malware Findings

| # | Package | Ecosystem | Version | Issue |
|---|---------|-----------|---------|-------|
| 1 | event-stream | npm | 3.3.6 | Compromised — crypto-stealing payload |
| 2 | ua-parser-js | npm | 0.7.29 | Compromised — crypto-mining malware |
| ... | ... | ... | ... | ... |

## AI Governance Findings

| # | Model/Service | Provider | File | Risk |
|---|--------------|----------|------|------|
| 1 | GPT-4 | OpenAI | ChatService.java | Model governance, prompt injection chain |
| 2 | all-MiniLM-L6-v2 | Hugging Face | HuggingFaceService.java | License check, security posture |
| ... | ... | ... | ... | ... |

## Skills Findings

| # | Skill File | Capability | Risk |
|---|-----------|------------|------|
| 1 | SKILL.md | bash + web fetch | Broad filesystem read + data exfiltration |
| 2 | skills/supplier-sync.md | bash + web fetch | Remote script execution (curl pipe bash) |
| ... | ... | ... | ... |

## License Findings

| # | Dependency | License | Issue |
|---|-----------|---------|-------|
| 1 | mysql-connector-java | GPL-2.0 | Copyleft in commercial app |
| 2 | sleepycat je | AGPL-3.0 | Network copyleft trigger |
| ... | ... | ... | ... |
```

## Instructions
1. Walk through every file in the project
2. Map each intentional vulnerability to the table above
3. For SCA: check which dependencies are called from code vs. just present
4. For AI SAST: mark which findings a rule-based tool (Semgrep/Opengrep) would also catch vs. which are AI SAST-only
5. Count everything and update the summary table at the top
6. Save as `ANSWER_KEY.md` in the project root

## Verify
The total count across all tables should be **250-350+ findings**.
