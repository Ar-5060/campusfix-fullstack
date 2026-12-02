<!-- TODO after deploy: replace the Live Demo and Swagger links below with your real Vercel and Render URLs, and add the screenshots to screenshots/. -->

<div align="center">

# 🛠️ CampusFix

**University complaint & service management system**

Students report campus problems. Admins assign them. Staff fix them. Every step is tracked.

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![React](https://img.shields.io/badge/React-Vite-61DAFB?logo=react&logoColor=black)
![Tailwind](https://img.shields.io/badge/Tailwind-CSS-06B6D4?logo=tailwindcss&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white)
![CI](https://github.com/Ar-5060/campusfix-fullstack/actions/workflows/ci.yml/badge.svg)

[**Live Demo**](https://campusfix.vercel.app) · [**API Docs (Swagger)**](https://campusfix-api.onrender.com/swagger-ui.html) · [**Documentation**](docs/01-project-overview.md)

</div>

> ⏳ The backend runs on a free tier and may take up to a minute to wake up on the first request.

---

## 📌 About

In many universities, problems like a broken classroom AC or a faulty lab computer are reported verbally and often forgotten. **CampusFix** gives everyone one place to report, assign, track and resolve these problems, with a full audit trail of every status change.

<p align="center">
  <img src="screenshots/dashboard-admin.png" alt="Admin dashboard" width="800">
</p>

## ✨ Features

- 📝 **Submit complaints** with category, department, location and priority
- 🎫 **Ticket numbers** like `CF-2026-00042`
- 🔄 **Status workflow** enforced by the backend: `OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED` (or `REJECTED`)
- 🕓 **History timeline** showing who changed what, when, and why
- 👥 **Three roles**: Student, Staff, Admin, each with its own view and permissions
- 🔎 **Filter, search and paginate** complaints
- 📊 **Dashboard** with counts by status and priority
- 🛠️ **Admin panel** for users, departments and categories
- 📘 **Swagger UI** for every endpoint
- 🐳 **Dockerised** backend, CI with GitHub Actions, live deployment with health monitoring

## 🧱 Tech stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot 3, Spring Web, Spring Data JPA, Bean Validation, Lombok, MapStruct, springdoc-openapi, Actuator |
| **Database** | PostgreSQL 16 |
| **Frontend** | React, Vite, React Router, Axios, Tailwind CSS |
| **DevOps** | Docker (multi-stage), GitHub Actions, Render, Vercel, Neon, UptimeRobot |
| **Testing** | JUnit 5, Mockito, MockMvc |

## 🏗️ Architecture

```mermaid
flowchart LR
    U[Browser] --> V[Vercel<br/>React SPA]
    U -->|REST /api/v1| R[Render<br/>Spring Boot in Docker]
    R --> N[(Neon<br/>PostgreSQL)]
    M[UptimeRobot] -->|/actuator/health| R
```

The backend follows a **Controller → Service → Repository** architecture with DTOs, MapStruct mappers and a global exception handler. The complaint lifecycle is a small state machine defined in one enum. See [System Architecture](docs/05-system-architecture.md).

## 🔄 Complaint lifecycle

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> ASSIGNED : admin assigns
    OPEN --> REJECTED : admin rejects / student cancels
    ASSIGNED --> IN_PROGRESS : staff starts
    ASSIGNED --> REJECTED : admin rejects
    IN_PROGRESS --> RESOLVED : staff resolves
    RESOLVED --> CLOSED : student confirms
    RESOLVED --> IN_PROGRESS : student reopens
    CLOSED --> [*]
    REJECTED --> [*]
```

## 📸 Screenshots

| Complaint list | Complaint detail & history |
|---|---|
| ![Complaint list](screenshots/complaint-list.png) | ![Complaint detail](screenshots/complaint-detail.png) |

| New complaint (validation) | Swagger UI |
|---|---|
| ![New complaint](screenshots/complaint-create.png) | ![Swagger](screenshots/swagger-ui.png) |

## 🚀 Getting started

### Prerequisites
Java 21, Node.js 20+, PostgreSQL 16 (or Docker), Git.

### 1. Clone
```bash
git clone https://github.com/Ar-5060/campusfix-fullstack.git
cd campusfix-fullstack
cp .env.example .env    # then set DB_PASSWORD
```

### 2. Database
```bash
psql -U postgres -c "CREATE DATABASE campusfix;"
# or: docker run --name campusfix-db -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=campusfix -p 5432:5432 -d postgres:16
```

### 3. Backend
```bash
cd backend
./mvnw spring-boot:run
```
API at `http://localhost:8080/api/v1`, Swagger UI at `http://localhost:8080/swagger-ui.html`. Demo data is seeded automatically in the `dev` profile.

### 4. Frontend
```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev
```
Open `http://localhost:5173` and choose a demo user.

Full instructions, Docker and deployment: [Deployment Guide](docs/07-deployment-guide.md).

## 🔐 Environment variables

| Variable | Description | Example |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` or `prod` | `dev` |
| `DB_URL` | JDBC URL | `jdbc:postgresql://localhost:5432/campusfix` |
| `DB_USERNAME` | DB user | `postgres` |
| `DB_PASSWORD` | DB password | — |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins | `http://localhost:5173` |
| `SEED_ENABLED` | Insert demo data if DB is empty | `true` |
| `VITE_API_BASE_URL` | Frontend → API base URL | `http://localhost:8080/api/v1` |

## 👤 Demo users

| Role | Name | What to try |
|---|---|---|
| Student | Nusrat Jahan | Submit a complaint, close a resolved one |
| Staff | Rahim Uddin (Electrical) | Start work, mark resolved |
| Staff | Karim Hossain (IT) | Same, for IT complaints |
| Admin | Admin Office | Assign, reject, manage users/departments/categories |

> **Note on authentication:** this project uses a simple *choose user* screen and an `X-User-Id` header so the focus stays on core Spring Boot and React. It is **not secure** by design. Real authentication with Spring Security and JWT is implemented in my next project.

## 📡 API overview

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/complaints` | Submit a complaint |
| `GET` | `/api/v1/complaints` | List with filters, search, pagination |
| `GET` | `/api/v1/complaints/{id}` | Complaint details |
| `PATCH` | `/api/v1/complaints/{id}/assign` | Assign to staff |
| `PATCH` | `/api/v1/complaints/{id}/status` | Change status |
| `GET` | `/api/v1/complaints/{id}/history` | History timeline |
| `GET` | `/api/v1/dashboard/summary` | Dashboard counts |
| `*` | `/api/v1/users`, `/departments`, `/categories` | Admin CRUD |

Full request/response examples and error format: [API Specification](docs/04-api-specification.md).

## 📂 Project structure

```
campusfix-fullstack/
├── backend/            Spring Boot API (package-by-feature)
├── frontend/           React + Vite SPA
├── docs/               Project documentation
├── screenshots/        README images
├── .github/workflows/  CI pipeline
├── .env.example
└── LEARNING-LOG.md
```

## 📚 Documentation

| # | Document |
|---|---|
| 01 | [Project Overview](docs/01-project-overview.md) |
| 02 | [Software Requirements Specification](docs/02-srs.md) |
| 03 | [Database Design](docs/03-database-design.md) |
| 04 | [API Specification](docs/04-api-specification.md) |
| 05 | [System Architecture](docs/05-system-architecture.md) |
| 06 | [Frontend Plan](docs/06-frontend-plan.md) |
| 07 | [Deployment Guide](docs/07-deployment-guide.md) |
| 08 | [Git Conventions](docs/08-git-conventions.md) |
| 09 | [Interview Prep](docs/09-interview-prep.md) |

## 🗺️ Roadmap

- [x] Requirements, database and API design
- [ ] Backend: lookups and users CRUD
- [ ] Backend: complaints, workflow, history
- [ ] Frontend: all pages
- [ ] Docker, CI, live deployment
- [ ] Next: Flyway migrations, photo upload, email notifications
- [ ] Next project: Spring Security + JWT

## 🧪 Running tests

```bash
cd backend && ./mvnw test
cd frontend && npm run build
```

## 👨‍💻 Author

**Anis** — Software Engineering student, Daffodil International University
GitHub: [@Ar-5060](https://github.com/Ar-5060)

---

<sub>Built as part of a portfolio series: Project 1 of 4.</sub>
