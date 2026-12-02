# 04 · API Specification

**Style:** REST over HTTPS, JSON request and response bodies
**Base URL (local):** `http://localhost:8080/api/v1`
**Base URL (production):** `https://<your-render-service>.onrender.com/api/v1`
**Interactive docs:** `/swagger-ui.html` · **OpenAPI JSON:** `/v3/api-docs`

---

## 1. Conventions

| Topic | Convention |
|---|---|
| Versioning | URL prefix `/api/v1` |
| Naming | Plural nouns for resources (`/complaints`), `kebab-case` paths, `camelCase` JSON fields |
| Ids | Numeric `Long` ids in paths. Ticket numbers (`CF-2026-00042`) are for display and search |
| Dates | ISO-8601 in UTC, e.g. `2026-12-02T10:15:30Z` |
| Enums | Uppercase strings, e.g. `IN_PROGRESS` |
| Create | `POST` → `201 Created` + `Location` header + body |
| Update | `PUT` replaces editable fields → `200 OK` |
| Actions | `PATCH` on a sub-resource for workflow actions (`/assign`, `/status`) → `200 OK` |
| Delete | `DELETE` → `204 No Content` (soft delete for users and categories) |
| Content type | `Content-Type: application/json` |

### 1.1 Acting user header (temporary, v1.0)

```
X-User-Id: 4
```

Every endpoint under `/complaints` and `/dashboard`, and every **write** under `/users`, `/departments` and `/categories`, needs this header. Read-only lookup endpoints (`GET /departments`, `GET /categories`, `GET /users?role=…`) do not, so the "Choose user" screen and the complaint form can load.

| Situation | Response |
|---|---|
| Header missing or not a number | `401 Unauthorized` |
| User id not found or inactive | `401 Unauthorized` |
| User exists but role not allowed | `403 Forbidden` |
| Complaint exists but the user may not see it | `404 Not Found` (does not reveal that it exists) |

> This header is a placeholder for authentication. In Project 2 the same `CurrentUser` is resolved from a JWT instead, and controllers do not change.

### 1.2 Pagination, sorting and filtering

List endpoints accept:

| Param | Default | Notes |
|---|---|---|
| `page` | `0` | Zero-based |
| `size` | `10` | Maximum `50` |
| `sort` | `createdAt,desc` | `field,direction`. Allowed fields: `createdAt`, `updatedAt`, `priority`, `status`, `title` |

Paged response shape:

```json
{
  "content": [ ... ],
  "page": 0,
  "size": 10,
  "totalElements": 42,
  "totalPages": 5,
  "first": true,
  "last": false
}
```

> We return our own `PageResponse<T>` instead of Spring's `Page` object. Spring's `PageImpl` JSON is not a stable contract (Spring Data warns about serialising it directly), and our shape is smaller and easier for the frontend.

---

## 2. Status codes

| Code | When |
|---|---|
| `200 OK` | Successful read or update |
| `201 Created` | Resource created |
| `204 No Content` | Successful delete |
| `400 Bad Request` | Validation failed, malformed JSON, wrong parameter type, business-rule input error |
| `401 Unauthorized` | Missing/invalid `X-User-Id` |
| `403 Forbidden` | Role or ownership does not allow the action |
| `404 Not Found` | Resource does not exist (or is not visible to the user) |
| `409 Conflict` | Duplicate unique value, invalid status transition, deleting something in use |
| `500 Internal Server Error` | Unexpected error (generic message, details only in server logs) |

---

## 3. Error format

Every error, from every endpoint, has this shape. It is produced by a single `@RestControllerAdvice` (`GlobalExceptionHandler`).

```json
{
  "timestamp": "2026-12-02T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_FAILED",
  "message": "One or more fields are invalid",
  "path": "/api/v1/complaints",
  "fieldErrors": [
    { "field": "title", "message": "Title must be between 5 and 120 characters" },
    { "field": "categoryId", "message": "Category is required" }
  ]
}
```

`fieldErrors` is present only for validation errors.

| `code` | HTTP | Thrown by |
|---|---|---|
| `VALIDATION_FAILED` | 400 | `MethodArgumentNotValidException` (Bean Validation) |
| `MALFORMED_REQUEST` | 400 | `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException` |
| `BAD_REQUEST` | 400 | `BadRequestException` (business input rule, e.g. assignee is not staff) |
| `UNAUTHORIZED` | 401 | `UnauthorizedException` (missing/unknown `X-User-Id`) |
| `FORBIDDEN` | 403 | `ForbiddenException` |
| `NOT_FOUND` | 404 | `ResourceNotFoundException` |
| `DUPLICATE_RESOURCE` | 409 | `DuplicateResourceException` (email, university ID, name, code) |
| `INVALID_STATUS_TRANSITION` | 409 | `InvalidStatusTransitionException` |
| `RESOURCE_IN_USE` | 409 | `ResourceInUseException` (delete a department with complaints) |
| `INTERNAL_ERROR` | 500 | Any other `Exception` |

---

## 4. Endpoint summary

| Method | Path | Who | Description |
|---|---|---|---|
| **Complaints** ||||
| `POST` | `/complaints` | STUDENT | Submit a complaint |
| `GET` | `/complaints` | All (scoped) | List / filter / search complaints |
| `GET` | `/complaints/{id}` | All (scoped) | Complaint details |
| `PUT` | `/complaints/{id}` | STUDENT (owner, `OPEN` only) | Edit a complaint |
| `PATCH` | `/complaints/{id}/assign` | ADMIN | Assign or reassign to staff |
| `PATCH` | `/complaints/{id}/status` | Depends on transition | Change status |
| `GET` | `/complaints/{id}/history` | All (scoped) | History timeline |
| **Dashboard** ||||
| `GET` | `/dashboard/summary` | All (scoped) | Counts by status and priority, recent complaints |
| **Users** ||||
| `GET` | `/users` | Public lookup | List users (filter by `role`, `active`) |
| `GET` | `/users/{id}` | Public lookup | User details |
| `POST` | `/users` | ADMIN | Create user |
| `PUT` | `/users/{id}` | ADMIN | Update user |
| `DELETE` | `/users/{id}` | ADMIN | Deactivate user (soft delete) |
| **Departments** ||||
| `GET` | `/departments` | Public lookup | List departments |
| `GET` | `/departments/{id}` | Public lookup | Department details |
| `POST` | `/departments` | ADMIN | Create department |
| `PUT` | `/departments/{id}` | ADMIN | Update department |
| `DELETE` | `/departments/{id}` | ADMIN | Delete (only if unused) |
| **Categories** ||||
| `GET` | `/categories` | Public lookup | List categories (`?active=true` for the form) |
| `GET` | `/categories/{id}` | Public lookup | Category details |
| `POST` | `/categories` | ADMIN | Create category |
| `PUT` | `/categories/{id}` | ADMIN | Update category |
| `DELETE` | `/categories/{id}` | ADMIN | Deactivate category (soft delete) |
| **Operations** ||||
| `GET` | `/actuator/health` | Public | Health check (outside `/api/v1`) |

---

## 5. Complaints

### 5.1 Submit a complaint
`POST /api/v1/complaints` · Role: `STUDENT`

**Request**
```http
POST /api/v1/complaints
X-User-Id: 4
Content-Type: application/json
```
```json
{
  "title": "AC not working in Room 304",
  "description": "The AC in AB-4 Room 304 has not been cooling since Monday. The class of 60 students is very uncomfortable.",
  "location": "Room 304, AB-4",
  "priority": "HIGH",
  "categoryId": 6,
  "departmentId": 1
}
```

**Response `201 Created`**
```http
Location: /api/v1/complaints/42
```
```json
{
  "id": 42,
  "ticketNo": "CF-2026-00042",
  "title": "AC not working in Room 304",
  "description": "The AC in AB-4 Room 304 has not been cooling since Monday. The class of 60 students is very uncomfortable.",
  "location": "Room 304, AB-4",
  "priority": "HIGH",
  "status": "OPEN",
  "category":   { "id": 6, "name": "Air Conditioning" },
  "department": { "id": 1, "name": "Software Engineering", "code": "SWE" },
  "createdBy":  { "id": 4, "fullName": "Nusrat Jahan", "role": "STUDENT" },
  "assignedTo": null,
  "resolutionNote": null,
  "resolvedAt": null,
  "createdAt": "2026-12-02T10:15:30Z",
  "updatedAt": "2026-12-02T10:15:30Z",
  "allowedActions": ["EDIT", "CANCEL"]
}
```

`allowedActions` tells the frontend which buttons to show for the **acting user**. The backend calculates it from the same rules it enforces, so the UI never has to duplicate the workflow logic. Possible values: `EDIT`, `CANCEL`, `ASSIGN`, `REASSIGN`, `START`, `RESOLVE`, `CLOSE`, `REOPEN`, `REJECT`.

**Errors:** `400 VALIDATION_FAILED`, `400 BAD_REQUEST` (inactive category), `401`, `403` (not a student), `404` (category or department not found).

### 5.2 List complaints
`GET /api/v1/complaints` · Role: all, scoped by role

| Query param | Type | Example |
|---|---|---|
| `status` | enum (repeatable) | `status=OPEN&status=ASSIGNED` |
| `priority` | enum | `HIGH` |
| `categoryId` | long | `6` |
| `departmentId` | long | `1` |
| `assignedToId` | long | `2` (admin only) |
| `q` | string | `projector` (searches title, description, ticket number; case-insensitive) |
| `page`, `size`, `sort` | | see [1.2](#12-pagination-sorting-and-filtering) |

Scope applied automatically: STUDENT → `createdBy = me`; STAFF → `assignedTo = me`; ADMIN → everything.

**Response `200 OK`** (list items use a lighter DTO)
```json
{
  "content": [
    {
      "id": 42,
      "ticketNo": "CF-2026-00042",
      "title": "AC not working in Room 304",
      "location": "Room 304, AB-4",
      "priority": "HIGH",
      "status": "ASSIGNED",
      "categoryName": "Air Conditioning",
      "departmentCode": "SWE",
      "createdByName": "Nusrat Jahan",
      "assignedToName": "Rahim Uddin",
      "createdAt": "2026-12-02T10:15:30Z",
      "updatedAt": "2026-12-02T11:02:10Z"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

### 5.3 Get complaint details
`GET /api/v1/complaints/{id}` → `200 OK` with the full complaint DTO (same shape as 5.1).
Errors: `401`, `404`.

### 5.4 Edit a complaint
`PUT /api/v1/complaints/{id}` · Role: owning `STUDENT`, only while `OPEN`

Request body is the same as 5.1. Response `200 OK` with the updated complaint. A history entry with action `UPDATED` is written.
Errors: `400`, `403` (not owner), `404`, `409 INVALID_STATUS_TRANSITION` (not `OPEN` anymore).

### 5.5 Assign or reassign
`PATCH /api/v1/complaints/{id}/assign` · Role: `ADMIN`

```json
{
  "staffId": 2,
  "note": "Electrical team, please check the AC power line first."
}
```

| Current status | Result |
|---|---|
| `OPEN` | status → `ASSIGNED`, history action `ASSIGNED` |
| `ASSIGNED` / `IN_PROGRESS` | status unchanged, assignee replaced, history action `REASSIGNED` |
| other | `409 INVALID_STATUS_TRANSITION` |

Response `200 OK` with the updated complaint.
Errors: `400 BAD_REQUEST` (`staffId` is not an active STAFF user), `403`, `404`, `409`.

### 5.6 Change status
`PATCH /api/v1/complaints/{id}/status`

```json
{
  "status": "RESOLVED",
  "note": "Replaced the AC capacitor. Cooling is back to normal."
}
```

Allowed transitions and actors are defined in the [SRS lifecycle table](02-srs.md#52-transition-table). `ASSIGNED` cannot be set here (use `/assign`).

Response `200 OK` with the updated complaint.

**Example error `409`**
```json
{
  "timestamp": "2026-12-02T12:00:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "INVALID_STATUS_TRANSITION",
  "message": "Cannot change status from OPEN to RESOLVED",
  "path": "/api/v1/complaints/42/status"
}
```

Errors: `400` (note missing when required), `403` (actor not allowed), `404`, `409`.

### 5.7 Complaint history
`GET /api/v1/complaints/{id}/history` → `200 OK`, oldest first (not paginated; a complaint has few entries).

```json
[
  {
    "id": 101,
    "action": "CREATED",
    "fromStatus": null,
    "toStatus": "OPEN",
    "changedBy": { "id": 4, "fullName": "Nusrat Jahan", "role": "STUDENT" },
    "assignee": null,
    "note": null,
    "changedAt": "2026-12-02T10:15:30Z"
  },
  {
    "id": 102,
    "action": "ASSIGNED",
    "fromStatus": "OPEN",
    "toStatus": "ASSIGNED",
    "changedBy": { "id": 1, "fullName": "Admin Office", "role": "ADMIN" },
    "assignee":  { "id": 2, "fullName": "Rahim Uddin", "role": "STAFF" },
    "note": "Electrical team, please check the AC power line first.",
    "changedAt": "2026-12-02T11:02:10Z"
  }
]
```

---

## 6. Dashboard

### 6.1 Summary
`GET /api/v1/dashboard/summary` · Role: all, scoped like the complaint list

```json
{
  "total": 37,
  "byStatus": {
    "OPEN": 8, "ASSIGNED": 6, "IN_PROGRESS": 5,
    "RESOLVED": 7, "CLOSED": 9, "REJECTED": 2
  },
  "byPriority": { "LOW": 6, "MEDIUM": 14, "HIGH": 12, "URGENT": 5 },
  "recent": [
    { "id": 42, "ticketNo": "CF-2026-00042", "title": "AC not working in Room 304",
      "status": "ASSIGNED", "priority": "HIGH", "updatedAt": "2026-12-02T11:02:10Z" }
  ]
}
```

Every status and priority key is always present (zero if none), so the frontend never has to handle missing keys.

---

## 7. Users

### 7.1 List users
`GET /api/v1/users?role=STAFF&active=true` → `200 OK`

```json
[
  {
    "id": 2,
    "fullName": "Rahim Uddin",
    "email": "rahim.uddin@campusfix.dev",
    "universityId": "EMP-1001",
    "phone": "01700000000",
    "role": "STAFF",
    "department": { "id": 5, "name": "Administration & Facilities", "code": "ADM" },
    "active": true,
    "createdAt": "2026-11-20T08:00:00Z"
  }
]
```

(Not paginated in v1.0: the user list is small. Add pagination if it grows.)

### 7.2 Create user
`POST /api/v1/users` · Role: `ADMIN`

```json
{
  "fullName": "Tanvir Ahmed",
  "email": "tanvir.ahmed@campusfix.dev",
  "universityId": "221-15-0002",
  "phone": "01800000000",
  "role": "STUDENT",
  "departmentId": 2
}
```
Response `201 Created` with the user DTO.
Errors: `400`, `403`, `404` (department), `409 DUPLICATE_RESOURCE` (email or university ID).

### 7.3 Update user
`PUT /api/v1/users/{id}` · Role: `ADMIN` · Body as 7.2 plus `"active": true|false`. Response `200 OK`.

### 7.4 Deactivate user
`DELETE /api/v1/users/{id}` · Role: `ADMIN` → `204 No Content`. Sets `active = false`; the row is kept because complaints and history reference it. An admin cannot deactivate themselves (`400`).

---

## 8. Departments

| Request | Body | Success |
|---|---|---|
| `GET /departments` | — | `200` list |
| `GET /departments/{id}` | — | `200` |
| `POST /departments` | `{ "name": "Software Engineering", "code": "SWE" }` | `201` |
| `PUT /departments/{id}` | same as POST | `200` |
| `DELETE /departments/{id}` | — | `204`, or `409 RESOURCE_IN_USE` if users or complaints reference it |

Response DTO:
```json
{ "id": 1, "name": "Software Engineering", "code": "SWE" }
```

## 9. Categories

| Request | Body | Success |
|---|---|---|
| `GET /categories?active=true` | — | `200` list |
| `GET /categories/{id}` | — | `200` |
| `POST /categories` | `{ "name": "Air Conditioning", "description": "AC units, ventilation" }` | `201` |
| `PUT /categories/{id}` | `{ "name": "...", "description": "...", "active": true }` | `200` |
| `DELETE /categories/{id}` | — | `204` (soft delete: `active = false`) |

Response DTO:
```json
{ "id": 6, "name": "Air Conditioning", "description": "AC units, ventilation", "active": true }
```

---

## 10. Health

`GET /actuator/health` (no `/api/v1` prefix)

```json
{ "status": "UP" }
```

Only `health` and `info` actuator endpoints are exposed. UptimeRobot calls this every 5 minutes.

---

## 11. Try it with curl

```bash
# List staff (no header needed)
curl http://localhost:8080/api/v1/users?role=STAFF

# Submit a complaint as student 4
curl -X POST http://localhost:8080/api/v1/complaints \
  -H "Content-Type: application/json" -H "X-User-Id: 4" \
  -d '{"title":"Projector not working","description":"Projector in Room 501 shows no signal from HDMI.","location":"Room 501, AB-4","priority":"HIGH","categoryId":2,"departmentId":1}'

# Assign it as admin 1
curl -X PATCH http://localhost:8080/api/v1/complaints/1/assign \
  -H "Content-Type: application/json" -H "X-User-Id: 1" \
  -d '{"staffId":3,"note":"IT team please check"}'

# Start and resolve as staff 3
curl -X PATCH http://localhost:8080/api/v1/complaints/1/status \
  -H "Content-Type: application/json" -H "X-User-Id: 3" -d '{"status":"IN_PROGRESS"}'
curl -X PATCH http://localhost:8080/api/v1/complaints/1/status \
  -H "Content-Type: application/json" -H "X-User-Id: 3" \
  -d '{"status":"RESOLVED","note":"Replaced HDMI cable"}'

# See the history
curl -H "X-User-Id: 4" http://localhost:8080/api/v1/complaints/1/history
```

A Postman/Bruno collection can be exported from `/v3/api-docs` (import the OpenAPI URL directly).
