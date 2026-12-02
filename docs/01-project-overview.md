# 01 · Project Overview

> **CampusFix** is a university complaint and service management system. Students report campus problems (a broken classroom AC, a faulty lab computer, a leaking washroom tap), staff pick them up and fix them, and administrators oversee the whole process. Every status change is recorded, so nothing gets lost and nobody has to ask "what happened to my complaint?"

| | |
|---|---|
| **Project type** | Full-stack web application (portfolio project 1 of 4) |
| **Backend** | Java 21, Spring Boot 3, Spring Data JPA, PostgreSQL 16 |
| **Frontend** | React (Vite), React Router, Axios, Tailwind CSS |
| **Deployment** | Vercel (frontend), Render via Docker (backend), Neon (database) |
| **Level** | Beginner to intermediate. Authentication with JWT is intentionally left for Project 2 |
| **Author** | Anis, Software Engineering student, Daffodil International University |

---

## 1. Problem statement

In most universities, campus maintenance problems are reported informally: a student tells a teacher, the teacher calls the office, the office tells a technician, and somewhere along the way the request is forgotten. This causes four recurring problems:

1. **No single place to report.** Students do not know whom to contact for which problem.
2. **No visibility.** Once a problem is reported, the student has no way to see whether anyone is working on it.
3. **No accountability.** Without a record, nobody can tell who was assigned, when, and what they did.
4. **No data.** Management cannot see which buildings, categories or departments generate the most problems, so they cannot plan maintenance or budgets.

## 2. Proposed solution

CampusFix gives the university one web application where:

- A **student** submits a complaint with a title, description, category, location and priority, then follows its progress.
- A **staff member** (technician, IT officer, maintenance worker) sees the complaints assigned to them, moves them through the workflow and writes a resolution note.
- An **administrator** reviews new complaints, assigns them to the right staff member, rejects invalid ones, and manages users, departments and categories.
- **Every status change is stored** in a history table with who changed it, when, and why. This makes the process transparent and auditable.

## 3. Objectives

| # | Objective | How it is measured |
|---|---|---|
| O1 | Give students a simple way to report a problem | A complaint can be submitted in under one minute from a single form |
| O2 | Make progress visible | Every complaint shows its current status and a full timeline of changes |
| O3 | Make responsibility clear | Every complaint in progress has exactly one assigned staff member |
| O4 | Give administrators an overview | A dashboard shows counts by status and priority |
| O5 | Demonstrate professional engineering practice | Layered architecture, DTOs, validation, global error handling, API docs, Docker, CI, live deployment |

## 4. Scope

### In scope (version 1.0)

- Complaint submission, listing, filtering, searching and pagination
- Complaint assignment to staff and status workflow (see the lifecycle in the [SRS](02-srs.md#5-complaint-status-lifecycle))
- Complaint history (audit trail) for every status change
- Management of users, departments and categories by the administrator
- Role-based behaviour for `STUDENT`, `STAFF` and `ADMIN`
- A dashboard with summary counts
- REST API documented with Swagger / OpenAPI
- Docker image for the backend, live deployment, health monitoring

### Out of scope (planned for later projects)

| Feature | Why it is out of scope now | Where it goes |
|---|---|---|
| Login with password, JWT, Spring Security | Kept separate so Project 1 stays focused on core Spring and React | Project 2 |
| File/photo upload for complaints | Needs file storage (S3/Cloudinary) | Future enhancement |
| Email or push notifications | Needs a mail provider and async processing | Future enhancement |
| Comments/chat on a complaint | Adds a second conversation model | Future enhancement |
| SLA timers and escalations | Needs scheduled jobs | Future enhancement |

> **About authentication in v1.0:** the app uses a *demo identity*. The frontend has a "Choose user" screen, and the selected user's id is sent in an `X-User-Id` header. The backend reads that header to know who is acting and applies role rules. This is **not secure** and is clearly documented as a placeholder; Project 2 replaces it with real authentication. Being upfront about this is a good interview talking point.

## 5. Stakeholders and users

| Role | Who they are | What they want |
|---|---|---|
| `STUDENT` | Any enrolled student | Report a problem quickly and see when it is fixed |
| `STAFF` | Maintenance, IT, electrical and facilities staff | A clear list of their assigned work |
| `ADMIN` | Facilities office / system administrator | Control over assignment, users, departments and categories, plus an overview |

## 6. Key features at a glance

- 📝 Submit a complaint with category, location and priority
- 🎫 Human-readable ticket numbers such as `CF-2026-00042`
- 🔄 Clear status workflow: `OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED` (or `REJECTED`)
- 🕓 Full history timeline for every complaint
- 🔎 Filter by status, priority, category, department; search by text; paginate results
- 📊 Dashboard with counts by status and priority
- 🛠️ Admin management of users, departments and categories
- 📘 Interactive API documentation via Swagger UI
- 🐳 Dockerised backend, deployed live with health monitoring

## 7. Success criteria for version 1.0

- [ ] All functional requirements in the [SRS](02-srs.md) marked **Must** are implemented
- [ ] The backend has unit tests for the service layer and at least one integration test per controller
- [ ] Swagger UI lists every endpoint with example requests
- [ ] The app is live on Vercel + Render + Neon and the health check is monitored
- [ ] The README lets a stranger run the project locally in under 10 minutes
- [ ] Anis can explain every design decision in the [interview prep](09-interview-prep.md)

## 8. Documentation map

| Document | Contents |
|---|---|
| [01 · Project Overview](01-project-overview.md) | This file |
| [02 · Software Requirements Specification](02-srs.md) | Roles, functional and non-functional requirements, use cases, status lifecycle |
| [03 · Database Design](03-database-design.md) | ER diagram, table schemas, relationships, indexes, seed data |
| [04 · API Specification](04-api-specification.md) | Every endpoint with request and response examples, error format |
| [05 · System Architecture](05-system-architecture.md) | Architecture diagram, request flow, backend package structure, configuration |
| [06 · Frontend Plan](06-frontend-plan.md) | Pages, routes, components, state, API layer, UI guidelines |
| [07 · Deployment Guide](07-deployment-guide.md) | Local setup, Docker, Neon, Render, Vercel, UptimeRobot, CI |
| [08 · Git Conventions](08-git-conventions.md) | Branching, commit messages, pull requests, releases |
| [09 · Interview Prep](09-interview-prep.md) | Elevator pitch, demo script, technical Q&A |
