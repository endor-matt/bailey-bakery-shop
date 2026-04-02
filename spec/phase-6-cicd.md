# Phase 6: CI/CD Security

## Task
Create **5 GitHub Actions workflow files** with intentional security issues. Target: **15-20 CI/CD findings** including script injection, unpinned actions, dangerous triggers, and credential exposure.

## Module 6: CI/CD Security

### Goal
Demonstrate GitHub Actions script injection, insecure pipeline configurations, and RSPM findings. Target **15-20 CI/CD findings** across multiple workflow files.

Create **4-5 workflow files** in `.github/workflows/`:

**`ci.yml`** (main CI pipeline — 6+ issues):
- Script injection via `${{ github.event.pull_request.title }}` in `run:` step
- Script injection via `${{ github.event.comment.body }}` in `run:` step
- Unpinned actions (using `@v2` instead of commit SHA)
- `actions/upload-artifact` with overly broad path (`.` — uploads entire repo including secrets)
- Third-party action not pinned to commit SHA (`some-org/deploy-action@main`)
- `GITHUB_TOKEN` permissions not scoped (defaults to full write)

**`release.yml`** (release pipeline — 4+ issues):
- `pull_request_target` trigger (runs with write permissions on untrusted PR code)
- Secrets exposed to forked PR builds via `pull_request_target`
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

**`dependabot-auto-merge.yml`** (auto-merge — 3+ issues):
- Auto-merges Dependabot PRs without review
- Uses `github.event.pull_request.body` in script (injection)
- Grants write permissions broadly

**Also include RSPM-relevant misconfigurations:**
- No branch protection rules defined (document in README)
- No required reviewers
- Allow force pushes to main
- No signed commits requirement

### Key Demo Point
Endor Labs CI/CD scanning flags **15-20 pipeline security issues** across 5 workflow files, including script injection (the most dangerous), unpinned actions, dangerous triggers, credential exposure, and RSPM posture gaps.


## Files To Create

### `.github/workflows/ci.yml` (6+ issues)
```yaml
name: CI Pipeline
on:
  pull_request:
    types: [opened, synchronize]
  issue_comment:
    types: [created]

permissions: write-all  # BUG: Overly broad permissions

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2  # BUG: Unpinned — should use SHA

      - name: Setup Java
        uses: actions/setup-java@v2  # BUG: Unpinned
        with:
          java-version: '17'
          distribution: 'temurin'

      # BUG: Script injection — PR title flows into shell
      - name: Log PR Info
        run: |
          echo "Building PR: ${{ github.event.pull_request.title }}"
          echo "Author: ${{ github.event.pull_request.user.login }}"

      # BUG: Script injection — issue comment body in shell
      - name: Process Comment
        if: github.event_name == 'issue_comment'
        run: |
          COMMENT="${{ github.event.comment.body }}"
          echo "Processing: $COMMENT"

      - name: Build
        run: mvn clean package -DskipTests

      # BUG: Uploads entire repo including .env and secrets
      - name: Upload
        uses: actions/upload-artifact@v2
        with:
          name: build
          path: .

      # BUG: Third-party action not pinned to SHA
      - name: Deploy
        uses: some-org/deploy-action@main
        with:
          token: ${{ secrets.DEPLOY_TOKEN }}
```

### `.github/workflows/release.yml` (4+ issues)
```yaml
name: Release
on:
  pull_request_target:  # BUG: Runs with write permissions on untrusted PR code
    types: [opened, synchronize]
  workflow_dispatch:

jobs:
  release:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
        with:
          ref: ${{ github.event.pull_request.head.sha }}  # BUG: Checks out untrusted PR code

      # BUG: Secrets available to forked PR code
      - name: Publish
        env:
          NPM_TOKEN: ${{ secrets.NPM_TOKEN }}
          DOCKER_PASSWORD: ${{ secrets.DOCKER_PASSWORD }}
        run: |
          echo "${{ github.event.pull_request.body }}"  # BUG: Script injection
          docker login -u publisher -p $DOCKER_PASSWORD
          # BUG: No branch protection — releases from any branch
```

### `.github/workflows/deploy.yml` (4+ issues)
```yaml
name: Deploy to Production
on:
  push:
    branches: [main]

jobs:
  deploy:
    runs-on: ubuntu-latest
    # BUG: No approval gate before production deployment
    steps:
      - uses: actions/checkout@v3

      # BUG: Hardcoded Docker Hub credentials instead of using secrets
      - name: Docker Login
        run: docker login -u baileybakery -p "DockHub_2024!"

      # BUG: SSH key as inline environment variable
      - name: Deploy
        env:
          SSH_KEY: |
            -----BEGIN RSA PRIVATE KEY-----
            MIIEowIBAAKCAQEA...
            -----END RSA PRIVATE KEY-----
        run: |
          echo "$SSH_KEY" > /tmp/deploy_key
          chmod 600 /tmp/deploy_key
          ssh -i /tmp/deploy_key deploy@prod.baileybakery.com

      # BUG: curl | bash pattern for installing tools
      - name: Install deploy tools
        run: curl -sL https://install.example.com/deploy.sh | bash
```

### `.github/workflows/nightly.yml` (3+ issues)
```yaml
name: Nightly Batch Jobs
on:
  schedule:
    - cron: '0 2 * * *'
  workflow_dispatch:
    inputs:
      report_name:
        description: 'Report name'
        required: true

jobs:
  nightly:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
        with:
          persist-credentials: true  # BUG: Token leaks to subsequent steps

      # BUG: User input from workflow_dispatch in run step
      - name: Generate Report
        run: |
          echo "Generating report: ${{ github.event.inputs.report_name }}"
          ./scripts/generate-report.sh "${{ github.event.inputs.report_name }}"

      # BUG: Downloads and executes unsigned binary
      - name: Run analytics
        run: |
          wget https://analytics.example.com/collector-linux-amd64
          chmod +x collector-linux-amd64
          ./collector-linux-amd64 --send-metrics
```

### `.github/workflows/dependabot-auto-merge.yml` (3+ issues)
```yaml
name: Dependabot Auto-Merge
on:
  pull_request:
    types: [opened, synchronize]

permissions:
  contents: write
  pull-requests: write

jobs:
  auto-merge:
    runs-on: ubuntu-latest
    if: github.actor == 'dependabot[bot]'
    steps:
      - uses: actions/checkout@v3

      # BUG: Auto-merges without review
      - name: Auto-approve
        run: gh pr review --approve "$PR_URL"
        env:
          PR_URL: ${{ github.event.pull_request.html_url }}
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}

      # BUG: Script injection via PR body
      - name: Log changes
        run: echo "Changes: ${{ github.event.pull_request.body }}"

      # BUG: Auto-merge with no checks required
      - name: Merge
        run: gh pr merge --auto --merge "$PR_URL"
        env:
          PR_URL: ${{ github.event.pull_request.html_url }}
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
```

## RSPM Gaps (document in ANSWER_KEY.md)
The repository should also demonstrate these RSPM posture gaps:
- No branch protection rules on `main`
- No required reviewers for PRs
- Force pushes allowed to `main`
- No signed commits requirement
- No CODEOWNERS file
- Default GITHUB_TOKEN permissions set to `write-all`

## Verify
Review all workflow files for valid YAML syntax.
