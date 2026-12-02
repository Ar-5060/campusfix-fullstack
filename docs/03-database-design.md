# 03 · Database Design

**Database:** PostgreSQL 16
**Schema:** `public`
**Tables:** `departments`, `users`, `categories`, `complaints`, `complaint_history`
**Naming:** `snake_case`, plural table names, `id` as primary key, `<table>_id` for foreign keys

---

## 1. Entity-relationship diagram

```mermaid
erDiagram
    DEPARTMENTS ||--o{ USERS : "has members"
    DEPARTMENTS ||--o{ COMPLAINTS : "owns"
    CATEGORIES  ||--o{ COMPLAINTS : "classifies"
    USERS       ||--o{ COMPLAINTS : "creates"
    USERS       |o--o{ COMPLAINTS : "is assigned"
    COMPLAINTS  ||--|{ COMPLAINT_HISTORY : "has"
    USERS       ||--o{ COMPLAINT_HISTORY : "changes"

    DEPARTMENTS {
        bigint id PK
        varchar name UK
        varchar code UK
        timestamptz created_at
        timestamptz updated_at
    }

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar university_id UK
        varchar phone
        varchar role "STUDENT | STAFF | ADMIN"
        bigint department_id FK "nullable"
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }

    CATEGORIES {
        bigint id PK
        varchar name UK
        varchar description
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }

    COMPLAINTS {
        bigint id PK
        varchar ticket_no UK
        varchar title
        text description
        varchar location
        varchar priority "LOW | MEDIUM | HIGH | URGENT"
        varchar status "OPEN ... CLOSED"
        bigint category_id FK
        bigint department_id FK
        bigint created_by FK
        bigint assigned_to FK "nullable"
        text resolution_note
        timestamptz resolved_at
        timestamptz created_at
        timestamptz updated_at
    }

    COMPLAINT_HISTORY {
        bigint id PK
        bigint complaint_id FK
        varchar from_status "nullable"
        varchar to_status
        varchar action "CREATED | ASSIGNED | REASSIGNED | STATUS_CHANGED | UPDATED"
        bigint changed_by FK
        bigint assignee_id FK "nullable"
        varchar note
        timestamptz changed_at
    }
```

### Relationship summary

| Relationship | Type | Rule |
|---|---|---|
| Department → Users | 1 : N | A user may belong to one department (nullable: admins may have none) |
| Department → Complaints | 1 : N | Every complaint belongs to exactly one department |
| Category → Complaints | 1 : N | Every complaint has exactly one category |
| User → Complaints (`created_by`) | 1 : N | Every complaint is created by one student |
| User → Complaints (`assigned_to`) | 0..1 : N | A complaint has zero or one assignee |
| Complaint → History | 1 : N (at least 1) | Every complaint has at least the `CREATED` entry |
| User → History (`changed_by`) | 1 : N | Every history entry records who acted |

`users` has **two** relationships with `complaints` (creator and assignee). In JPA these are two separate `@ManyToOne` fields on `Complaint`. This is a common interview question.

---

## 2. Table definitions

All timestamps are `TIMESTAMPTZ` stored in UTC. Enum-like columns are `VARCHAR` with a `CHECK` constraint and mapped in JPA with `@Enumerated(EnumType.STRING)` (never `ORDINAL`, because reordering an enum would silently corrupt data).

### 2.1 `departments`

| Column | Type | Null | Default | Constraint / note |
|---|---|:---:|---|---|
| `id` | `BIGINT` | No | identity | PK |
| `name` | `VARCHAR(100)` | No | | Unique. e.g. "Software Engineering" |
| `code` | `VARCHAR(10)` | No | | Unique, uppercase. e.g. "SWE" |
| `created_at` | `TIMESTAMPTZ` | No | `now()` | |
| `updated_at` | `TIMESTAMPTZ` | No | `now()` | |

### 2.2 `users`

| Column | Type | Null | Default | Constraint / note |
|---|---|:---:|---|---|
| `id` | `BIGINT` | No | identity | PK |
| `full_name` | `VARCHAR(100)` | No | | |
| `email` | `VARCHAR(150)` | No | | Unique (stored lowercase) |
| `university_id` | `VARCHAR(30)` | No | | Unique. Student ID or employee ID |
| `phone` | `VARCHAR(20)` | Yes | | |
| `role` | `VARCHAR(20)` | No | | `CHECK (role IN ('STUDENT','STAFF','ADMIN'))` |
| `department_id` | `BIGINT` | Yes | | FK → `departments.id` |
| `active` | `BOOLEAN` | No | `true` | Soft delete flag |
| `created_at` | `TIMESTAMPTZ` | No | `now()` | |
| `updated_at` | `TIMESTAMPTZ` | No | `now()` | |

> No password column in v1.0. Project 2 adds `password_hash` when Spring Security and JWT are introduced.

### 2.3 `categories`

| Column | Type | Null | Default | Constraint / note |
|---|---|:---:|---|---|
| `id` | `BIGINT` | No | identity | PK |
| `name` | `VARCHAR(60)` | No | | Unique |
| `description` | `VARCHAR(255)` | Yes | | |
| `active` | `BOOLEAN` | No | `true` | Inactive categories are hidden on the form |
| `created_at` | `TIMESTAMPTZ` | No | `now()` | |
| `updated_at` | `TIMESTAMPTZ` | No | `now()` | |

### 2.4 `complaints`

| Column | Type | Null | Default | Constraint / note |
|---|---|:---:|---|---|
| `id` | `BIGINT` | No | identity | PK |
| `ticket_no` | `VARCHAR(20)` | Yes* | | Unique. `CF-2026-00042`. *Filled right after insert, inside the same transaction |
| `title` | `VARCHAR(120)` | No | | |
| `description` | `TEXT` | No | | |
| `location` | `VARCHAR(120)` | No | | e.g. "Room 304, AB-4" |
| `priority` | `VARCHAR(10)` | No | `'MEDIUM'` | `CHECK (priority IN ('LOW','MEDIUM','HIGH','URGENT'))` |
| `status` | `VARCHAR(20)` | No | `'OPEN'` | `CHECK (status IN ('OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED','REJECTED'))` |
| `category_id` | `BIGINT` | No | | FK → `categories.id` |
| `department_id` | `BIGINT` | No | | FK → `departments.id` |
| `created_by` | `BIGINT` | No | | FK → `users.id` |
| `assigned_to` | `BIGINT` | Yes | | FK → `users.id` |
| `resolution_note` | `TEXT` | Yes | | Set when status becomes `RESOLVED` |
| `resolved_at` | `TIMESTAMPTZ` | Yes | | Set when status becomes `RESOLVED` |
| `created_at` | `TIMESTAMPTZ` | No | `now()` | |
| `updated_at` | `TIMESTAMPTZ` | No | `now()` | |

### 2.5 `complaint_history`

| Column | Type | Null | Default | Constraint / note |
|---|---|:---:|---|---|
| `id` | `BIGINT` | No | identity | PK |
| `complaint_id` | `BIGINT` | No | | FK → `complaints.id`, `ON DELETE CASCADE` |
| `from_status` | `VARCHAR(20)` | Yes | | `NULL` for the `CREATED` entry |
| `to_status` | `VARCHAR(20)` | No | | |
| `action` | `VARCHAR(20)` | No | | `CHECK (action IN ('CREATED','ASSIGNED','REASSIGNED','STATUS_CHANGED','UPDATED'))` |
| `changed_by` | `BIGINT` | No | | FK → `users.id` |
| `assignee_id` | `BIGINT` | Yes | | FK → `users.id`. The staff member for `ASSIGNED`/`REASSIGNED` actions |
| `note` | `VARCHAR(1000)` | Yes | | Reason, resolution note, etc. |
| `changed_at` | `TIMESTAMPTZ` | No | `now()` | |

History rows are **append-only**: the application inserts them but never updates or deletes them.

---

## 3. Indexes

Primary keys and unique constraints create indexes automatically. These extra indexes support the most common queries:

| Index | Columns | Supports |
|---|---|---|
| `idx_complaints_status` | `status` | Filter by status, dashboard counts |
| `idx_complaints_created_by` | `created_by` | "My complaints" for students |
| `idx_complaints_assigned_to` | `assigned_to` | "Assigned to me" for staff |
| `idx_complaints_category` | `category_id` | Filter by category |
| `idx_complaints_department` | `department_id` | Filter by department |
| `idx_complaints_created_at` | `created_at DESC` | Default sort (newest first) |
| `idx_history_complaint` | `complaint_id, changed_at` | History timeline in order |
| `idx_users_role` | `role` | Staff dropdown on assignment |

---

## 4. Full DDL (reference)

In v1.0 Hibernate creates the schema (`ddl-auto: update`), so this script is a **reference** that shows the intended schema and constraints. It is also the starting point for moving to Flyway migrations later (`V1__init.sql`).

```sql
CREATE TABLE departments (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    code        VARCHAR(10)  NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name      VARCHAR(100) NOT NULL,
    email          VARCHAR(150) NOT NULL UNIQUE,
    university_id  VARCHAR(30)  NOT NULL UNIQUE,
    phone          VARCHAR(20),
    role           VARCHAR(20)  NOT NULL
                   CHECK (role IN ('STUDENT','STAFF','ADMIN')),
    department_id  BIGINT REFERENCES departments(id),
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE categories (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         VARCHAR(60)  NOT NULL UNIQUE,
    description  VARCHAR(255),
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE complaints (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ticket_no        VARCHAR(20)  UNIQUE,
    title            VARCHAR(120) NOT NULL,
    description      TEXT         NOT NULL,
    location         VARCHAR(120) NOT NULL,
    priority         VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM'
                     CHECK (priority IN ('LOW','MEDIUM','HIGH','URGENT')),
    status           VARCHAR(20)  NOT NULL DEFAULT 'OPEN'
                     CHECK (status IN ('OPEN','ASSIGNED','IN_PROGRESS',
                                       'RESOLVED','CLOSED','REJECTED')),
    category_id      BIGINT NOT NULL REFERENCES categories(id),
    department_id    BIGINT NOT NULL REFERENCES departments(id),
    created_by       BIGINT NOT NULL REFERENCES users(id),
    assigned_to      BIGINT REFERENCES users(id),
    resolution_note  TEXT,
    resolved_at      TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE complaint_history (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    complaint_id  BIGINT NOT NULL REFERENCES complaints(id) ON DELETE CASCADE,
    from_status   VARCHAR(20),
    to_status     VARCHAR(20) NOT NULL,
    action        VARCHAR(20) NOT NULL
                  CHECK (action IN ('CREATED','ASSIGNED','REASSIGNED',
                                    'STATUS_CHANGED','UPDATED')),
    changed_by    BIGINT NOT NULL REFERENCES users(id),
    assignee_id   BIGINT REFERENCES users(id),
    note          VARCHAR(1000),
    changed_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_complaints_status      ON complaints (status);
CREATE INDEX idx_complaints_created_by  ON complaints (created_by);
CREATE INDEX idx_complaints_assigned_to ON complaints (assigned_to);
CREATE INDEX idx_complaints_category    ON complaints (category_id);
CREATE INDEX idx_complaints_department  ON complaints (department_id);
CREATE INDEX idx_complaints_created_at  ON complaints (created_at DESC);
CREATE INDEX idx_history_complaint      ON complaint_history (complaint_id, changed_at);
CREATE INDEX idx_users_role             ON users (role);
```

> **Tip:** Hibernate's `ddl-auto: update` does not create `CHECK` constraints from `@Enumerated` on every version, and it never drops or renames columns. That is fine for v1.0. Moving to Flyway with this script as `V1__init.sql` is the first planned upgrade (see [Interview Prep](09-interview-prep.md)).

---

## 5. JPA mapping notes

| Topic | Decision | Why |
|---|---|---|
| Primary keys | `@GeneratedValue(strategy = GenerationType.IDENTITY)` with `Long` | Matches PostgreSQL identity columns; simple |
| Enums | `@Enumerated(EnumType.STRING)` | Readable in the DB; safe if enum order changes |
| Relationships | `@ManyToOne(fetch = FetchType.LAZY)` everywhere | Avoids loading the whole graph; fetch what each query needs |
| N+1 queries | `@EntityGraph(attributePaths = {"category","department","createdBy","assignedTo"})` on list queries | Loads list rows and their related names in one query |
| Complaint → history | No `@OneToMany` collection on `Complaint`; history is read through `ComplaintHistoryRepository` | Keeps the aggregate small and avoids accidental loading of long histories |
| Timestamps | `@CreationTimestamp` / `@UpdateTimestamp` with `Instant` (or a `BaseEntity` with JPA auditing) | Consistent, timezone-safe |
| Filtering | `JpaSpecificationExecutor<Complaint>` + a small `ComplaintSpecifications` class | Optional filters without writing a query per combination |
| Lombok on entities | `@Getter @Setter @NoArgsConstructor`, **not** `@Data` | `@Data` generates `equals/hashCode/toString` over lazy relations, which causes bugs and infinite loops |
| Ticket number | After `save()`, set `ticketNo = "CF-%d-%05d".formatted(year, id)` in the same `@Transactional` method | Simple, unique (based on the PK), no extra sequence needed |

Example entity (abridged):

```java
@Entity
@Table(name = "complaints")
@Getter @Setter @NoArgsConstructor
public class Complaint extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_no", unique = true, length = 20)
    private String ticketNo;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 120)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority = Priority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ComplaintStatus status = ComplaintStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @Column(columnDefinition = "TEXT")
    private String resolutionNote;

    private Instant resolvedAt;
}
```

---

## 6. Seed data

A `DataSeeder` (`CommandLineRunner`, enabled with `app.seed.enabled=true`) inserts demo data **only when the `users` table is empty**, so restarts never duplicate rows.

**Departments**

| code | name |
|---|---|
| SWE | Software Engineering |
| CSE | Computer Science & Engineering |
| EEE | Electrical & Electronic Engineering |
| BBA | Business Administration |
| ADM | Administration & Facilities |

**Categories:** Electrical, IT & Network, Plumbing, Furniture, Cleaning & Hygiene, Air Conditioning, Security, Other

**Users**

| Name | Role | Department | University ID |
|---|---|---|---|
| Admin Office | ADMIN | ADM | EMP-0001 |
| Rahim Uddin | STAFF | ADM | EMP-1001 (Electrical) |
| Karim Hossain | STAFF | ADM | EMP-1002 (IT) |
| Nusrat Jahan | STUDENT | SWE | 221-35-0001 |
| Tanvir Ahmed | STUDENT | CSE | 221-15-0002 |

**Complaints:** about 12 sample complaints spread across every status (with matching history rows), so the dashboard and filters look realistic in a demo.

> Seed names are fictional demo data.
