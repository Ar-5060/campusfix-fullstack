# 09 · Interview Prep

How to present CampusFix in an interview, plus the questions you are most likely to be asked and strong answers to them. Practise saying the answers out loud in your own words; do not memorise them word for word.

---

## 1. Elevator pitch (30 seconds)

> "CampusFix is a full-stack complaint management system for universities. Students report problems like a broken AC or a faulty lab PC, admins assign them to staff, and staff move them through a clear workflow until they're resolved. Every status change is stored as an audit trail. I built the backend with Spring Boot 3 and Java 21 using a layered architecture with DTOs, MapStruct, validation and global error handling, the frontend with React and Tailwind, and deployed it with Docker on Render, PostgreSQL on Neon, and the frontend on Vercel. It's live, so I can show you."

## 2. Two-minute version (structure)

1. **Problem** (15 s): complaints get lost because they are reported verbally; nobody can track them.
2. **Solution** (20 s): one app, three roles, a status workflow, a history trail.
3. **Architecture** (30 s): React SPA → REST API → PostgreSQL; Controller-Service-Repository; DTOs; state machine in an enum.
4. **Interesting decision** (30 s): pick one, e.g. `allowedActions` computed by the backend, or the transition table, or history in the same transaction.
5. **Deployment** (15 s): Docker multi-stage, Render, Neon, Vercel, CI, UptimeRobot.
6. **What's next** (10 s): JWT security in my next project, Flyway, file uploads.

## 3. Live demo script (3–4 minutes)

Open the site 2–3 minutes before the interview so the free backend is awake.

| Step | Show | Say |
|---|---|---|
| 1 | Choose user → **Nusrat (Student)** | "Authentication is intentionally simplified in this project; I add JWT in my next one." |
| 2 | New complaint with an empty title → submit | "Validation runs on both sides; this error message came from the backend's standard error format." |
| 3 | Fill it properly → submit | "A ticket number is generated and the first history entry is written." |
| 4 | Switch to **Admin** → complaint list → filter `OPEN` | "Admins see everything; filters are stored in the URL." |
| 5 | Open the complaint → **Assign** to Rahim | "Assigning moves it to ASSIGNED and records who did it." |
| 6 | Switch to **Rahim (Staff)** → Start work → Mark resolved with a note | "The buttons come from `allowedActions` the backend calculates, so the UI never duplicates the rules." |
| 7 | Show the **history timeline** | "Every change is an append-only history row saved in the same transaction." |
| 8 | Swagger UI → try `PATCH /status` with `OPEN → RESOLVED` | "Invalid transitions return 409 with a clear error code." |
| 9 | GitHub: README, docs folder, CI badge, commit history | "I keep docs, conventional commits and CI as I would in a team." |

---

## 4. Technical questions and answers

### Architecture and design

**Q1. Why did you use the Controller → Service → Repository architecture?**
It separates concerns. Controllers handle HTTP only (paths, validation, status codes). Services hold the business rules and transactions. Repositories handle data access. This makes services unit-testable with mocks, keeps controllers thin, and lets me change one layer (for example, how the user is identified) without touching the others.

**Q2. Why use DTOs instead of returning entities?**
Three reasons. Security: the client cannot set fields like `status` or `createdBy` by sending extra JSON (mass-assignment). Stability: I can change the database model without breaking the API contract. Correctness: entities have lazy relations, and serialising them directly causes `LazyInitializationException` or infinite recursion between bidirectional relations.

**Q3. Why MapStruct and not manual mapping or ModelMapper?**
MapStruct generates plain Java mapping code at compile time, so it is fast, type-safe and errors show up at build time. ModelMapper uses reflection at runtime, which is slower and fails silently on renamed fields. Manual mapping works but becomes repetitive.

**Q4. How do you enforce the complaint workflow?**
The allowed transitions live in one place, a map inside the `ComplaintStatus` enum with a `canTransitionTo()` method. The service checks that first, then checks whether the acting user's role is allowed to make that transition, then checks required fields like the resolution note. An invalid transition throws `InvalidStatusTransitionException`, which becomes a `409 Conflict`. The same rules produce `allowedActions` for the frontend.

**Q5. What is `allowedActions` and why is it computed on the backend?**
It is a list in the complaint response telling the frontend which buttons the current user may see, like `START` or `RESOLVE`. If the frontend calculated it, I would have the workflow rules in two languages that could drift apart. With this approach, the backend is the single source of truth and the UI stays simple.

**Q6. Why package by feature instead of by layer?**
All files for one feature (controller, service, repository, DTOs, mapper) sit together, so changing "complaints" means working in one folder. Package-by-layer is fine for tiny apps but becomes hard to navigate as the number of features grows.

### Database and JPA

**Q7. Explain your database schema.**
Five tables. `departments` and `categories` are lookups. `users` has a role and an optional department. `complaints` references category, department, the creating user and an optional assigned user. `complaint_history` stores one row per change with from-status, to-status, who changed it, and a note. Foreign keys, unique and check constraints enforce integrity in the database, not just in Java.

**Q8. `users` relates to `complaints` twice. How did you map that?**
Two separate `@ManyToOne` fields on `Complaint`: `createdBy` mapped to `created_by`, and `assignedTo` mapped to `assigned_to`. Each has its own `@JoinColumn`. `assignedTo` is nullable because a new complaint has no assignee yet.

**Q9. Why `EnumType.STRING` and not `ORDINAL`?**
`ORDINAL` stores the position number. If someone adds or reorders an enum value, existing rows suddenly mean something else. `STRING` stores the name, which is readable and safe.

**Q10. What is the N+1 problem and how did you avoid it?**
Loading a list of N complaints, then lazily loading each complaint's category or user, triggers 1 + N queries. I avoid it with `@EntityGraph` on the list query, so related entities are fetched with a join in one query, and by mapping to DTOs inside the transaction.

**Q11. Why did you set `spring.jpa.open-in-view` to false?**
Open-in-view keeps the database session open during JSON rendering, which hides lazy-loading queries happening in the web layer and holds connections longer. Turning it off forces all data access to happen in the service's transaction, which makes queries explicit and predictable.

**Q12. How do you keep the status change and history consistent?**
Both writes happen in the same `@Transactional` service method. If saving the history fails, the status change is rolled back too, so there is never a status change without a history row.

**Q13. Why is history not a `@OneToMany` on `Complaint`?**
History is append-only and can grow long. Keeping it out of the `Complaint` entity avoids accidentally loading it every time a complaint is loaded. It is read through its own repository only when the history endpoint is called.

**Q14. You use `ddl-auto: update`. Is that OK in production?**
For a portfolio project it is acceptable, but it is not best practice. `update` never drops or renames columns and gives no version history of schema changes. In a real project I would use Flyway with versioned SQL migrations and set `ddl-auto: validate`. I already have the full DDL written in the docs, which becomes `V1__init.sql`. That is my first planned upgrade.

**Q15. How do you generate the ticket number?**
After saving the complaint, I use its generated ID: `CF-2026-00042`. It is done in the same transaction, so the ticket is unique because the ID is unique, and I don't need an extra sequence.

**Q16. How does filtering work with many optional parameters?**
I use JPA Specifications. Each filter (status, priority, category, search text, role scope) is a small `Specification`, and the service combines only the ones that were provided. This avoids writing a repository method for every combination.

### API and errors

**Q17. How does error handling work?**
Services throw custom exceptions like `ResourceNotFoundException` or `InvalidStatusTransitionException`. One `@RestControllerAdvice` catches them and returns a consistent JSON body with timestamp, status, a machine-readable `code`, a message, the path and field errors for validation. Unknown exceptions return a generic 500 message while the full stack trace is logged on the server only.

**Q18. Why `PATCH /complaints/{id}/status` instead of `PUT /complaints/{id}`?**
A status change is an action with its own rules, permissions and side effects (history, `resolvedAt`). A separate endpoint makes that intent explicit, keeps the request body small, and avoids letting a general update bypass the workflow.

**Q19. When do you return 400, 403, 404 and 409?**
400 when the input itself is invalid. 403 when the user is known but not allowed. 404 when the resource does not exist, and also when a student requests someone else's complaint, so I don't reveal that it exists. 409 when the request is valid but conflicts with the current state, like a duplicate email or an invalid transition.

**Q20. Why your own `PageResponse` instead of returning Spring's `Page`?**
Spring's `PageImpl` JSON contains many internal fields and is not a stable API contract; Spring Data itself warns against serialising it directly. My own record exposes exactly what the frontend needs: content, page, size, totals.

**Q21. How did you document the API?**
With springdoc-openapi. Swagger UI is generated from the controllers and DTO annotations, and I configured the `X-User-Id` header globally so every endpoint can be tried from the browser.

### Security

**Q22. There is no login. Isn't that insecure?**
Yes, and it is deliberate and documented. Project 1 focuses on core Spring and React. The acting user comes from an `X-User-Id` header resolved by a custom argument resolver into a `CurrentUser` object. Anyone could fake that header, so it is not for real data. In my next project I add Spring Security with JWT; because controllers only depend on `CurrentUser`, only the resolver needs to change.

**Q23. What security measures *are* in place?**
Input validation on every request, JPA parameter binding against SQL injection, CORS limited to the frontend origin, secrets only in environment variables, a non-root user in the Docker image, only health and info actuator endpoints exposed, generic 500 messages without stack traces, and ownership checks in the service layer.

### Frontend

**Q24. How is the frontend structured?**
Pages per route, reusable components (badges, forms, table, modals), an `api/` layer with one Axios client, and a small context for the current user. Each page loads its own data with `useEffect` and keeps loading, error and data in `useState`.

**Q25. How do you handle API errors in React?**
An Axios response interceptor converts every error into one shape: status, code, message, field errors. Forms map field errors onto inputs, and pages show the message in an alert. Network errors get a friendly "cannot reach server" message.

**Q26. Why keep filters in the URL?**
Refreshing the page, using the back button or sharing a link keeps the same filtered view. It is also one less piece of state to manage manually.

**Q27. What does the cleanup function in your `useEffect` do?**
It sets an `ignore` flag so that if the component unmounts or the filters change before a request finishes, the old response does not overwrite newer state. This prevents race conditions.

### DevOps

**Q28. Explain your Dockerfile.**
It is a multi-stage build. The first stage uses a Maven + JDK image to download dependencies (cached separately from source) and build the jar. The second stage copies only the jar into a slim JRE image and runs it as a non-root user. The final image is much smaller and contains no build tools.

**Q29. How do you manage configuration across environments?**
Spring profiles. `application.yml` has shared settings with environment-variable placeholders, `application-dev.yml` has local defaults and SQL logging, `application-prod.yml` has production settings. Render sets `SPRING_PROFILES_ACTIVE=prod` and the database credentials as environment variables.

**Q30. What happens when you push to `main`?**
GitHub Actions builds and tests both apps. Render rebuilds the Docker image and redeploys the backend, and Vercel rebuilds the frontend. UptimeRobot keeps checking `/actuator/health`.

**Q31. Why is the first request sometimes slow?**
Render's free tier puts the service to sleep after inactivity, and the JVM needs time to start. UptimeRobot pings it every 5 minutes to reduce that, and the UI shows a "waking up the server" message. On a paid tier or with a lighter runtime this would not happen.

### Testing

**Q32. How did you test it?**
Unit tests for the `ComplaintStatus` transition rules, Mockito tests for `ComplaintService` (permissions, required notes, history writing), and MockMvc integration tests for controllers that check status codes, JSON shape and the error format. CI runs them on every push.

### Reflection

**Q33. What was the hardest part?**
*(Answer from your LEARNING-LOG.md with a real story. Structure: situation → what went wrong → how you found it → what you changed → what you learned. Good candidates: the MapStruct + Lombok processor order, `LazyInitializationException`, CORS on deployment, or getting Neon's JDBC URL right.)*

**Q34. What would you improve with more time?**
Spring Security with JWT (planned for Project 2), Flyway migrations, Testcontainers for integration tests against real PostgreSQL, photo upload for complaints, email notifications on status change, SLA deadlines with escalation, and React Query for caching on the frontend.

**Q35. How would this scale to a whole university with many users?**
The backend is stateless, so it can run several instances behind a load balancer. Indexed columns cover the common filters, and every list is paginated. Next steps would be caching lookups like categories, moving notifications to an async queue, and adding read replicas if reads grow.

---

## 5. Concepts to revise before interviews

- [ ] HTTP methods, idempotency (`PUT` vs `PATCH` vs `POST`), status codes
- [ ] Spring IoC/DI, bean scopes, `@Component` vs `@Service` vs `@Repository`
- [ ] `@Transactional`: propagation basics, why it fails on self-invocation, `readOnly`
- [ ] JPA entity lifecycle, lazy vs eager, N+1, `@EntityGraph`
- [ ] Bean Validation, `@Valid` vs `@Validated`
- [ ] `@RestControllerAdvice`, `@ExceptionHandler`
- [ ] Java records, `Optional`, streams, enums with behaviour
- [ ] SQL joins, indexes, foreign keys, normalisation (1NF–3NF)
- [ ] React: props vs state, `useEffect` dependencies and cleanup, controlled inputs, keys in lists
- [ ] CORS: what a preflight request is and why it happens
- [ ] Docker: image vs container, layers and caching, multi-stage builds
- [ ] Git: merge vs rebase, resolving conflicts
