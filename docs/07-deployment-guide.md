# 07 · Deployment Guide

This guide covers running CampusFix locally, building the Docker image, and deploying it for free:

| Part | Service | Notes |
|---|---|---|
| Database | **Neon** (PostgreSQL 16) | Serverless Postgres; free tier suspends when idle |
| Backend | **Render** Web Service (Docker) | Free tier sleeps after ~15 min without traffic |
| Frontend | **Vercel** | Static Vite build, auto-deploys from GitHub |
| Monitoring | **UptimeRobot** | Pings `/actuator/health` every 5 minutes |
| CI | **GitHub Actions** | Builds and tests on push and pull request |

> Free-tier limits change from time to time. Check each provider's current pricing page before relying on a specific number.

---

## 1. Prerequisites

| Tool | Version | Check |
|---|---|---|
| JDK | 21 | `java -version` |
| Maven | 3.9+ (or the included `./mvnw`) | `./mvnw -v` |
| Node.js | 20 LTS or newer | `node -v` |
| PostgreSQL | 16 (local) | `psql --version` |
| Docker | Latest Docker Desktop / Engine | `docker -v` |
| Git | any recent | `git --version` |

---

## 2. Run locally

### 2.1 Database

Create the database once:

```bash
psql -U postgres -h localhost -p 5432 -c "CREATE DATABASE campusfix;"
```

> **No local Postgres?** Run one in Docker instead:
> ```bash
> docker run --name campusfix-db -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=campusfix \
>   -p 5432:5432 -d postgres:16
> ```

### 2.2 Environment variables

Copy the example file and fill in your password:

```bash
cp .env.example .env
```

```dotenv
# .env  (never commit this file)
SPRING_PROFILES_ACTIVE=dev
DB_URL=jdbc:postgresql://localhost:5432/campusfix
DB_USERNAME=postgres
DB_PASSWORD=your_local_password
CORS_ALLOWED_ORIGINS=http://localhost:5173
SEED_ENABLED=true
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

Spring Boot does not read `.env` files by itself. Use one of:
- **IntelliJ IDEA:** Run Configuration → *Environment variables* → paste the values (or use the EnvFile plugin).
- **Terminal (macOS/Linux/Git Bash):** `set -a; source .env; set +a` before running.
- **PowerShell:** `Get-Content .env | ForEach-Object { if ($_ -match '^([^#=]+)=(.*)$') { [Environment]::SetEnvironmentVariable($matches[1], $matches[2]) } }`

The `dev` profile also has safe defaults (`localhost:5432/campusfix`, `postgres`), so only the password usually needs setting.

### 2.3 Backend

```bash
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Check:
- API: http://localhost:8080/api/v1/categories
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

### 2.4 Frontend

```bash
cd frontend
cp .env.example .env.local      # VITE_API_BASE_URL=http://localhost:8080/api/v1
npm install
npm run dev
```

Open http://localhost:5173, pick a user on the *Choose user* screen, and try the full flow.

---

## 3. Docker (backend)

### 3.1 `backend/Dockerfile`

Multi-stage build: a large image compiles the jar, a small JRE image runs it.

```dockerfile
# ---------- build stage ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache dependencies first (only re-downloaded when pom.xml changes)
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

COPY src ./src
RUN mvn -q -B clean package -DskipTests

# ---------- run stage ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Run as a non-root user
RUN useradd --system --create-home spring
USER spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
# Keep memory within small free-tier instances
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

`backend/.dockerignore`:
```
target/
.idea/
*.iml
.env
```

### 3.2 Build and run locally

```bash
cd backend
docker build -t campusfix-backend .

# On Docker Desktop (Windows/macOS) the host DB is reachable at host.docker.internal
docker run --rm -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=dev \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/campusfix \
  -e DB_USERNAME=postgres \
  -e DB_PASSWORD=your_local_password \
  campusfix-backend
```

### 3.3 Optional: `docker-compose.yml` (repo root)

Runs Postgres and the backend together with one command (`docker compose up --build`).

```yaml
services:
  db:
    image: postgres:16
    environment:
      POSTGRES_DB: campusfix
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports: ["5432:5432"]
    volumes: [db-data:/var/lib/postgresql/data]
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres"]
      interval: 5s
      retries: 10

  backend:
    build: ./backend
    depends_on:
      db: { condition: service_healthy }
    environment:
      SPRING_PROFILES_ACTIVE: dev
      DB_URL: jdbc:postgresql://db:5432/campusfix
      DB_USERNAME: postgres
      DB_PASSWORD: postgres
      CORS_ALLOWED_ORIGINS: http://localhost:5173
    ports: ["8080:8080"]

volumes:
  db-data:
```

---

## 4. Database on Neon

1. Sign up at neon.tech and create a project named **campusfix**, Postgres **16**, region closest to your Render region (e.g. Singapore for both).
2. Create a database `campusfix` (or use the default `neondb`).
3. Open **Connection details**. Neon shows a URL like:
   ```
   postgresql://campusfix_owner:AbC123xyz@ep-cool-name-123456.ap-southeast-1.aws.neon.tech/campusfix?sslmode=require
   ```
4. Convert it to the three variables Spring needs:

   | Variable | Value |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://ep-cool-name-123456.ap-southeast-1.aws.neon.tech/campusfix?sslmode=require` |
   | `DB_USERNAME` | `campusfix_owner` |
   | `DB_PASSWORD` | `AbC123xyz` |

   Note: the JDBC URL starts with `jdbc:postgresql://` and does **not** contain the username and password.
5. Keep these values secret. They go into Render's environment settings only.

---

## 5. Backend on Render

1. Push the repo to GitHub.
2. In Render: **New → Web Service → Build and deploy from a Git repository** → select `campusfix-fullstack`.
3. Settings:

   | Setting | Value |
   |---|---|
   | Name | `campusfix-api` |
   | Region | Same region as Neon (e.g. Singapore) |
   | Branch | `main` |
   | Root directory | `backend` |
   | Runtime / Language | **Docker** |
   | Dockerfile path | `./Dockerfile` |
   | Instance type | Free |
   | Health check path | `/actuator/health` |

4. **Environment variables:**

   | Key | Value |
   |---|---|
   | `SPRING_PROFILES_ACTIVE` | `prod` |
   | `DB_URL` | *(from Neon)* |
   | `DB_USERNAME` | *(from Neon)* |
   | `DB_PASSWORD` | *(from Neon)* |
   | `CORS_ALLOWED_ORIGINS` | `https://campusfix.vercel.app` *(fill in after step 6; you can update it later)* |
   | `SEED_ENABLED` | `true` *(first deploy only, so the demo has data; the seeder skips when data exists)* |

   Render sets `PORT` automatically; `server.port: ${PORT:8080}` picks it up.

5. Click **Create Web Service**. The first build takes a few minutes. When the log shows `Started CampusFixApplication`, open:
   - `https://campusfix-api.onrender.com/actuator/health` → `{"status":"UP"}`
   - `https://campusfix-api.onrender.com/swagger-ui.html`

Auto-deploy is on by default: every push to `main` rebuilds the service.

---

## 6. Frontend on Vercel

1. Add `frontend/vercel.json` so that refreshing a deep link (e.g. `/complaints/42`) does not 404:
   ```json
   {
     "rewrites": [{ "source": "/(.*)", "destination": "/index.html" }]
   }
   ```
2. In Vercel: **Add New → Project → Import** `campusfix-fullstack`.
3. Settings:

   | Setting | Value |
   |---|---|
   | Framework preset | Vite |
   | Root directory | `frontend` |
   | Build command | `npm run build` |
   | Output directory | `dist` |
   | Environment variable | `VITE_API_BASE_URL` = `https://campusfix-api.onrender.com/api/v1` |

4. Deploy. Copy the production URL (e.g. `https://campusfix.vercel.app`) and put it in Render's `CORS_ALLOWED_ORIGINS`, then redeploy the backend.

> `VITE_` variables are baked into the bundle **at build time**. After changing one in Vercel, trigger a redeploy.

---

## 7. Monitoring with UptimeRobot

1. Create a free account at uptimerobot.com.
2. **Add New Monitor:**

   | Field | Value |
   |---|---|
   | Monitor type | HTTP(s) |
   | Friendly name | CampusFix API |
   | URL | `https://campusfix-api.onrender.com/actuator/health` |
   | Interval | 5 minutes |
   | Alert contact | your email |

3. Optional: add a second monitor for the Vercel URL and create a public **status page** to link from the README.

This gives uptime alerts and keeps the free Render instance from sleeping most of the time, so interview demos load quickly. Before an interview, open the live site 2–3 minutes early anyway.

---

## 8. Continuous integration (GitHub Actions)

`.github/workflows/ci.yml`

```yaml
name: CI

on:
  push:
    branches: [main]
  pull_request:
    branches: [main]

jobs:
  backend:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: backend
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
      - name: Build and test
        run: ./mvnw -B verify

  frontend:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: frontend
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: npm
          cache-dependency-path: frontend/package-lock.json
      - run: npm ci
      - run: npm run lint --if-present
      - run: npm run build
```

Integration tests use the `test` profile with H2 (or Testcontainers), so CI does not need a real database. Add the CI badge to the README:

```markdown
![CI](https://github.com/Ar-5060/campusfix-fullstack/actions/workflows/ci.yml/badge.svg)
```

> If `./mvnw` fails with "Permission denied" in CI, run `git update-index --chmod=+x backend/mvnw` once and commit.

---

## 9. Release checklist

- [ ] CI is green on `main`
- [ ] `/actuator/health` returns `UP` on Render
- [ ] Swagger UI loads on Render
- [ ] Vercel site loads, *Choose user* lists seeded users
- [ ] Full flow works live: submit → assign → start → resolve → close
- [ ] Deep link refresh works (e.g. reload `/complaints/1`)
- [ ] No CORS errors in the browser console
- [ ] `SEED_ENABLED` set back to `false` (optional; the seeder is idempotent)
- [ ] UptimeRobot monitor is green
- [ ] README live links and screenshots updated
- [ ] Git tag created (e.g. `v1.0.0`) — see [Git Conventions](08-git-conventions.md)

---

## 10. Troubleshooting

| Symptom | Likely cause | Fix |
|---|---|---|
| `Connection refused` to `localhost:5432` | Postgres not running | Start the service or the Docker container |
| `FATAL: password authentication failed` | Wrong `DB_PASSWORD` | Check env vars in the run configuration |
| `The connection attempt failed` on Neon | Missing `sslmode=require` or wrong host | Copy the host again; keep `?sslmode=require` |
| Browser: *blocked by CORS policy* | Frontend origin not in `CORS_ALLOWED_ORIGINS` | Add the exact origin (no trailing slash) and redeploy |
| Vercel 404 on page refresh | Missing SPA rewrite | Add `vercel.json` (section 6) |
| Frontend calls `undefined/complaints` | `VITE_API_BASE_URL` not set at build time | Set it in Vercel and redeploy |
| First request takes ~1 minute | Render free instance waking up | Expected; UptimeRobot reduces it. Show a "waking up" message in the UI |
| Render: *Out of memory* / restarts | JVM heap too big for the instance | Keep `-XX:MaxRAMPercentage=75`, avoid heavy dependencies |
| MapStruct fields are `null` | Lombok/MapStruct processor order | Add `lombok-mapstruct-binding`, Lombok before MapStruct |
| `LazyInitializationException` | Accessing a lazy relation outside a transaction (`open-in-view: false`) | Map to DTO inside the `@Transactional` service method or use `@EntityGraph` |
