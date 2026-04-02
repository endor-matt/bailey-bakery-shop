# Phase 4: Container Scanning

## Task
Create Dockerfiles, docker-compose files, and Kubernetes manifests with intentional misconfigurations. Target: **20-30 container findings** (Dockerfile misconfigs + OS-level CVEs from base images).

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


## Files To Create

### `Dockerfile` (main app — 6+ misconfigs)
```dockerfile
# BUG: Outdated, vulnerable base image with many OS CVEs
FROM openjdk:11-jdk-slim-buster

# BUG: Running as root (no USER directive)

# BUG: Installing unnecessary packages that expand attack surface
RUN apt-get update && apt-get install -y curl wget netcat vim ssh sudo

# BUG: Copying secrets into the image layer
COPY src/main/resources/keys/ /app/keys/
COPY .env /app/.env

COPY target/bailey-bakery.jar /app/bailey-bakery.jar

# BUG: Exposing debug and SSH ports
EXPOSE 8080 5005 22

# BUG: Using shell form instead of exec form (PID 1 signal handling issues)
CMD java -jar /app/bailey-bakery.jar

# Missing: HEALTHCHECK, no multi-stage build (build tools in prod image), no .dockerignore
```

### `Dockerfile.worker` (background order processor)
```dockerfile
# BUG: Outdated Node.js with known CVEs
FROM node:14-alpine

# BUG: npm install with --unsafe-perm
RUN npm install -g --unsafe-perm order-processor

# BUG: Running as root
WORKDIR /app
COPY . .
RUN npm install

# BUG: No HEALTHCHECK
CMD ["node", "worker.js"]
```

### `Dockerfile.nginx` (reverse proxy)
```dockerfile
# BUG: Old nginx version
FROM nginx:1.18

# BUG: Default config with server_tokens on (version disclosure)
# BUG: No TLS configuration
# BUG: No rate limiting
COPY nginx.conf /etc/nginx/nginx.conf
EXPOSE 80
```

### `docker-compose.yml`
```yaml
version: '3.8'
services:
  app:
    build: .
    ports:
      - "8080:8080"
      - "5005:5005"  # BUG: Debug port exposed
    environment:
      POSTGRES_PASSWORD: "supersecretdbpassword"  # BUG: Hardcoded
      REDIS_PASSWORD: "redis_pass_123"             # BUG: Hardcoded
      MONGO_INITDB_ROOT_PASSWORD: "mongo_root_123" # BUG: Hardcoded
    volumes:
      - /var/run/docker.sock:/var/run/docker.sock  # BUG: Docker socket mount
      - /tmp:/app/tmp                               # BUG: Host tmp mount
    privileged: true  # BUG: Privileged mode
    network_mode: host  # BUG: Host networking
    # Missing: resource limits, health checks, read-only filesystem, no-new-privileges

  db:
    image: postgres:12  # BUG: Outdated version
    environment:
      POSTGRES_PASSWORD: "supersecretdbpassword"
    volumes:
      - db-data:/var/lib/postgresql/data
    # Missing: resource limits, health checks

  redis:
    image: redis:5  # BUG: Outdated version
    # BUG: No password auth configured in command
    # Missing: resource limits
```

### `docker-compose.dev.yml`
```yaml
version: '3.8'
services:
  app:
    ports:
      - "5005:5005"   # BUG: Java debug port
      - "9090:9090"   # BUG: Actuator/metrics
    environment:
      SPRING_PROFILES_ACTIVE: dev
      JAVA_TOOL_OPTIONS: "-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"
    volumes:
      - .:/app  # BUG: Entire source mounted writable
```

### `k8s/deployment.yaml`
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: bailey-bakery
spec:
  template:
    spec:
      containers:
      - name: app
        image: bailey-bakery:latest  # BUG: Using :latest tag
        securityContext:
          privileged: true           # BUG: Privileged
          runAsUser: 0               # BUG: Running as root
          allowPrivilegeEscalation: true  # BUG
        # Missing: resource limits, readiness/liveness probes
        volumeMounts:
        - name: host-path
          mountPath: /host
      volumes:
      - name: host-path
        hostPath:
          path: /                    # BUG: Mounting host root filesystem
      # Missing: NetworkPolicy, PodSecurityPolicy/Standards, serviceAccountName
```

## Verify
```bash
docker build -t bailey-bakery .
docker build -f Dockerfile.worker -t bailey-bakery-worker .
```
