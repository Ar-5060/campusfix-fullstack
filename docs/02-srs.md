# 02 · Software Requirements Specification (SRS)

**Product:** CampusFix — University Complaint & Service Management System
**Version:** 1.0
**Status:** Approved for implementation

---

## 1. Introduction

### 1.1 Purpose
This document describes what CampusFix version 1.0 must do. It is the reference for implementation, testing and demonstration. Anything not written here is out of scope for v1.0.

### 1.2 Definitions

| Term | Meaning |
|---|---|
| **Complaint** | A report of a campus problem submitted by a student. Also called a *ticket*. |
| **Ticket number** | Human-readable identifier, format `CF-<year>-<5-digit id>`, e.g. `CF-2026-00042` |
| **Category** | The type of problem: Electrical, IT & Network, Plumbing, Furniture, Cleaning, etc. |
| **Department** | The academic or administrative unit the problem belongs to (e.g. CSE, EEE, Library) |
| **Assignee** | The staff member responsible for resolving a complaint |
| **History entry** | One record of a status change: from, to, who, when, note |
| **Acting user** | The user performing a request, identified by the `X-User-Id` header in v1.0 |

### 1.3 References
- [01 · Project Overview](01-project-overview.md)
- [03 · Database Design](03-database-design.md)
- [04 · API Specification](04-api-specification.md)

---

## 2. Overall description

### 2.1 Product perspective
CampusFix is a standalone web application with three parts: a React single-page application, a Spring Boot REST API and a PostgreSQL database. The frontend talks to the backend only over HTTPS using JSON.

### 2.2 User roles and permissions

| Capability | STUDENT | STAFF | ADMIN |
|---|:---:|:---:|:---:|
| Submit a complaint | ✅ | ❌ | ❌ |
| View own complaints | ✅ | — | — |
| View complaints assigned to self | — | ✅ | — |
| View all complaints | ❌ | ❌ | ✅ |
| Edit own complaint while `OPEN` | ✅ | ❌ | ❌ |
| Cancel (reject) own complaint while `OPEN` | ✅ | ❌ | ❌ |
| Assign / reassign a complaint | ❌ | ❌ | ✅ |
| Start work / mark resolved | ❌ | ✅ (own assigned only) | ✅ |
| Close a resolved complaint | ✅ (own only) | ❌ | ✅ |
| Reject a complaint | ❌ | ❌ | ✅ |
| View history of a visible complaint | ✅ | ✅ | ✅ |
| Manage users, departments, categories | ❌ | ❌ | ✅ |
| View dashboard summary | ✅ (own data) | ✅ (own data) | ✅ (all data) |

### 2.3 Operating environment
- Modern desktop and mobile browsers (Chrome, Edge, Firefox, Safari — latest two versions)
- Backend: Java 21 runtime in a Docker container
- Database: PostgreSQL 16

### 2.4 Design and implementation constraints
- C1. Backend must follow the Controller → Service → Repository layered architecture.
- C2. Entities are never returned directly from controllers; DTOs are used for all input and output.
- C3. No Spring Security or JWT in v1.0 (reserved for Project 2).
- C4. Configuration secrets come from environment variables, never from committed files.
- C5. Only free hosting tiers are used (Vercel, Render, Neon, UptimeRobot).

### 2.5 Assumptions
- A1. Users are created by the administrator (no self-registration in v1.0).
- A2. Each complaint has exactly one category and one department.
- A3. At most one staff member is assigned to a complaint at a time.

---

## 3. Functional requirements

Priority uses **MoSCoW**: **M**ust, **S**hould, **C**ould.

### 3.1 Complaint management

| ID | Requirement | Priority |
|---|---|:---:|
| FR-01 | A student can submit a complaint with title, description, category, department, location and priority. | M |
| FR-02 | The system generates a unique ticket number (`CF-YYYY-NNNNN`) for every new complaint. | M |
| FR-03 | A new complaint starts with status `OPEN` and an initial history entry (`null → OPEN`). | M |
| FR-04 | A student sees only their own complaints; staff see only complaints assigned to them; admins see all. | M |
| FR-05 | Complaint lists support filtering by status, priority, category and department. | M |
| FR-06 | Complaint lists support text search on title, description and ticket number. | S |
| FR-07 | Complaint lists are paginated and sortable (default: newest first). | M |
| FR-08 | A student can edit title, description, location, category and priority of their own complaint only while it is `OPEN`. | S |
| FR-09 | Any user who can see a complaint can view its details and full history. | M |

### 3.2 Workflow and assignment

| ID | Requirement | Priority |
|---|---|:---:|
| FR-10 | An admin can assign an `OPEN` complaint to an active `STAFF` user; status becomes `ASSIGNED`. | M |
| FR-11 | An admin can reassign an `ASSIGNED` or `IN_PROGRESS` complaint to another staff member; status is unchanged but a history entry is written. | S |
| FR-12 | Status changes must follow the lifecycle in [section 5](#5-complaint-status-lifecycle). Invalid transitions return HTTP `409 Conflict`. | M |
| FR-13 | Moving to `RESOLVED` requires a resolution note. Moving to `REJECTED` requires a reason. | M |
| FR-14 | Every status change, assignment and reassignment creates a history entry with previous status, new status, acting user, timestamp and optional note. | M |
| FR-15 | `resolvedAt` is set when a complaint becomes `RESOLVED`. | S |

### 3.3 Administration

| ID | Requirement | Priority |
|---|---|:---:|
| FR-16 | An admin can create, view, update and deactivate users. Users are never hard-deleted (history must keep its references). | M |
| FR-17 | An admin can create, view, update and delete departments. A department in use cannot be deleted (`409`). | M |
| FR-18 | An admin can create, view, update and deactivate categories. Inactive categories are hidden from the complaint form. | M |
| FR-19 | Email and university ID must be unique across users. | M |

### 3.4 Dashboard

| ID | Requirement | Priority |
|---|---|:---:|
| FR-20 | The dashboard shows total complaints and counts by status, scoped to what the acting user can see. | M |
| FR-21 | The dashboard shows counts by priority. | S |
| FR-22 | The dashboard shows the 5 most recently updated complaints. | C |

### 3.5 Demo identity (temporary)

| ID | Requirement | Priority |
|---|---|:---:|
| FR-23 | The frontend offers a "Choose user" screen listing active users grouped by role. | M |
| FR-24 | Every request that acts on behalf of a user sends `X-User-Id`. A missing or unknown id on a protected endpoint returns `401`; a forbidden action returns `403`. | M |

### 3.6 API and operations

| ID | Requirement | Priority |
|---|---|:---:|
| FR-25 | All endpoints are documented in Swagger UI at `/swagger-ui.html`. | M |
| FR-26 | A health endpoint is exposed at `/actuator/health`. | M |
| FR-27 | All errors use one consistent JSON error format (see [API spec](04-api-specification.md#3-error-format)). | M |

---

## 4. Use cases

### 4.1 Use case diagram

```mermaid
flowchart LR
    S([Student])
    T([Staff])
    A([Admin])

    subgraph CampusFix
        UC1[Submit complaint]
        UC2[View my complaints]
        UC3[Edit / cancel open complaint]
        UC4[View complaint history]
        UC5[Close resolved complaint]
        UC6[View assigned complaints]
        UC7[Start work]
        UC8[Mark resolved]
        UC9[Assign / reassign complaint]
        UC10[Reject complaint]
        UC11[Manage users]
        UC12[Manage departments & categories]
        UC13[View dashboard]
    end

    S --> UC1 & UC2 & UC3 & UC4 & UC5 & UC13
    T --> UC6 & UC7 & UC8 & UC4 & UC13
    A --> UC9 & UC10 & UC11 & UC12 & UC4 & UC13 & UC7 & UC8 & UC5
```

### 4.2 Detailed use cases

#### UC1 — Submit complaint
| | |
|---|---|
| **Actor** | Student |
| **Precondition** | Student is selected as the acting user |
| **Main flow** | 1. Student opens *New Complaint*. 2. System loads active categories and departments. 3. Student fills title, description, category, department, location, priority. 4. Student submits. 5. System validates input, saves the complaint with status `OPEN`, generates the ticket number and writes the first history entry. 6. System shows the complaint detail page with the ticket number. |
| **Alternate flow** | 5a. Validation fails → system returns `400` with field errors; form shows messages next to each field. |
| **Postcondition** | Complaint exists with status `OPEN` and one history entry |
| **Requirements** | FR-01, FR-02, FR-03 |

#### UC9 — Assign complaint
| | |
|---|---|
| **Actor** | Admin |
| **Precondition** | Complaint status is `OPEN` (assign) or `ASSIGNED`/`IN_PROGRESS` (reassign) |
| **Main flow** | 1. Admin opens a complaint. 2. Admin clicks *Assign* and selects a staff member from a dropdown of active staff. 3. Admin optionally adds a note and confirms. 4. System sets `assignedTo`, changes status to `ASSIGNED` (if it was `OPEN`) and writes a history entry. |
| **Alternate flows** | 4a. Selected user is not `STAFF` or inactive → `400`. 4b. Complaint is `RESOLVED`, `CLOSED` or `REJECTED` → `409`. |
| **Requirements** | FR-10, FR-11, FR-14 |

#### UC7 / UC8 — Start work and mark resolved
| | |
|---|---|
| **Actor** | Staff (assignee) or Admin |
| **Precondition** | Complaint is `ASSIGNED` (start) or `IN_PROGRESS` (resolve) |
| **Main flow** | 1. Staff opens an assigned complaint. 2. Staff clicks *Start work* → status `IN_PROGRESS`. 3. After fixing the problem, staff clicks *Mark resolved*, writes a resolution note and confirms → status `RESOLVED`, `resolvedAt` set. Each step writes a history entry. |
| **Alternate flows** | Staff who is not the assignee → `403`. Missing resolution note → `400`. |
| **Requirements** | FR-12, FR-13, FR-14, FR-15 |

#### UC5 — Close resolved complaint
| | |
|---|---|
| **Actor** | Student (owner) or Admin |
| **Precondition** | Complaint is `RESOLVED` |
| **Main flow** | Student confirms the problem is fixed and clicks *Close* → status `CLOSED`, history entry written. |
| **Alternate flow** | Student says the problem is not fixed → clicks *Reopen* → status `IN_PROGRESS` with a required note. |
| **Requirements** | FR-12, FR-14 |

#### UC10 — Reject complaint
| | |
|---|---|
| **Actor** | Admin (any `OPEN`/`ASSIGNED` complaint) or Student (own `OPEN` complaint, i.e. cancel) |
| **Main flow** | Actor clicks *Reject* / *Cancel*, enters a reason, confirms → status `REJECTED`, history entry written. |
| **Requirements** | FR-12, FR-13 |

---

## 5. Complaint status lifecycle

### 5.1 State diagram

```mermaid
stateDiagram-v2
    [*] --> OPEN : Student submits
    OPEN --> ASSIGNED : Admin assigns staff
    OPEN --> REJECTED : Admin rejects / student cancels
    ASSIGNED --> IN_PROGRESS : Assignee starts work
    ASSIGNED --> REJECTED : Admin rejects
    IN_PROGRESS --> RESOLVED : Assignee resolves (note required)
    RESOLVED --> CLOSED : Owner or admin confirms
    RESOLVED --> IN_PROGRESS : Owner reopens (note required)
    CLOSED --> [*]
    REJECTED --> [*]
```

### 5.2 Transition table

This table is the single source of truth. The backend enforces it in `ComplaintStatus.canTransitionTo()` and the service layer checks who is allowed.

| From | To | Allowed actor | Note required |
|---|---|---|:---:|
| — | `OPEN` | Student (on create) | No |
| `OPEN` | `ASSIGNED` | Admin (via assign endpoint) | No |
| `OPEN` | `REJECTED` | Admin, or owning student | **Yes** |
| `ASSIGNED` | `IN_PROGRESS` | Assignee, Admin | No |
| `ASSIGNED` | `REJECTED` | Admin | **Yes** |
| `IN_PROGRESS` | `RESOLVED` | Assignee, Admin | **Yes** (resolution note) |
| `RESOLVED` | `CLOSED` | Owning student, Admin | No |
| `RESOLVED` | `IN_PROGRESS` | Owning student, Admin | **Yes** (why it is not fixed) |
| `CLOSED`, `REJECTED` | — | Nobody (terminal states) | — |

Reassignment (`ASSIGNED`/`IN_PROGRESS` → same status, new assignee) is not a status change but still writes a history entry.

### 5.3 Priorities

| Value | Meaning | Example |
|---|---|---|
| `LOW` | Cosmetic or minor inconvenience | Broken chair in a corridor |
| `MEDIUM` | Affects comfort or one person's work | One lab PC not booting |
| `HIGH` | Affects a whole class or room | Classroom projector not working |
| `URGENT` | Safety risk or campus-wide impact | Exposed wire, water leak near power socket |

---

## 6. Non-functional requirements

| ID | Category | Requirement |
|---|---|---|
| NFR-01 | Performance | List and detail endpoints respond in < 500 ms (p95) for up to 10,000 complaints on the hosted database, excluding free-tier cold start. |
| NFR-02 | Performance | List endpoints are always paginated; maximum page size is 50. |
| NFR-03 | Availability | `/actuator/health` is monitored every 5 minutes by UptimeRobot. Free-tier cold starts (up to ~60 s) are accepted and documented. |
| NFR-04 | Usability | The UI is responsive from 360 px (mobile) to 1440 px (desktop) wide. |
| NFR-05 | Usability | Every form shows field-level validation messages and disables the submit button while saving. |
| NFR-06 | Usability | Every status is shown with a consistent coloured badge across the app. |
| NFR-07 | Reliability | Status change and its history entry are saved in one database transaction; either both succeed or neither does. |
| NFR-08 | Data integrity | Foreign keys, `NOT NULL`, unique and check constraints are enforced at the database level, not only in Java. |
| NFR-09 | Maintainability | Backend follows Controller → Service → Repository; entity-to-DTO mapping uses MapStruct. |
| NFR-10 | Maintainability | Service layer has unit tests; each controller has at least one integration test. CI runs on every push. |
| NFR-11 | Security | Secrets (DB credentials) come only from environment variables. `.env` files are git-ignored; `.env.example` is committed. |
| NFR-12 | Security | CORS allows only the configured frontend origin(s). |
| NFR-13 | Security | All user input is validated with Bean Validation; SQL is generated by JPA with bound parameters (no string-built SQL). |
| NFR-14 | Security (known limitation) | The `X-User-Id` demo identity is not secure and must not be used for real data. Replaced in Project 2. |
| NFR-15 | Observability | Errors are logged with a request path; unexpected exceptions are logged with a stack trace but return a generic message to the client. |
| NFR-16 | Portability | The backend runs identically locally and in production via Docker. |
| NFR-17 | Documentation | API is self-documented with OpenAPI; README explains local setup in under 10 minutes. |

---

## 7. Validation rules

| Field | Rules |
|---|---|
| `complaint.title` | Required, 5–120 characters |
| `complaint.description` | Required, 10–2000 characters |
| `complaint.location` | Required, 2–120 characters (e.g. "Room 304, AB-4") |
| `complaint.priority` | Required, one of `LOW`, `MEDIUM`, `HIGH`, `URGENT` |
| `complaint.categoryId` | Required, must reference an active category |
| `complaint.departmentId` | Required, must reference an existing department |
| `status change note` | Required when the target is `RESOLVED`, `REJECTED`, or reopen to `IN_PROGRESS`; max 1000 characters |
| `user.fullName` | Required, 2–100 characters |
| `user.email` | Required, valid email, unique, max 150 characters |
| `user.universityId` | Required, 3–30 characters, unique (e.g. `221-35-1234` for a student) |
| `user.role` | Required, one of `STUDENT`, `STAFF`, `ADMIN` |
| `department.name` | Required, 2–100 characters, unique |
| `department.code` | Required, 2–10 uppercase letters, unique (e.g. `CSE`, `SWE`) |
| `category.name` | Required, 2–60 characters, unique |

---

## 8. Acceptance checklist

- [ ] A student can submit a complaint and sees a ticket number.
- [ ] A student cannot see another student's complaint (returns `404` to avoid leaking existence).
- [ ] An admin can assign a complaint; the assignee sees it in their list.
- [ ] The assignee can move it to `IN_PROGRESS` and `RESOLVED`; another staff member gets `403`.
- [ ] `RESOLVED` without a note returns `400`.
- [ ] `OPEN → RESOLVED` returns `409`.
- [ ] The history tab shows every change in order with actor names.
- [ ] Deleting a department that has complaints returns `409`.
- [ ] Invalid form input shows field-level errors in the UI.
- [ ] Swagger UI and `/actuator/health` work on the live backend.
