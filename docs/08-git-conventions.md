# 08 · Git Conventions

These conventions keep the history clean and readable, which interviewers often look at.

---

## 1. Repository layout

```
campusfix-fullstack/
├── backend/                 # Spring Boot app
├── frontend/                # React + Vite app
├── docs/                    # These documents
├── screenshots/             # Images used in README
├── .github/
│   ├── workflows/ci.yml
│   └── pull_request_template.md
├── .env.example
├── .gitignore
├── docker-compose.yml       # optional
├── LEARNING-LOG.md
└── README.md
```

## 2. Branching strategy

A simple **GitHub Flow**: `main` is always deployable, all work happens on short-lived branches.

```mermaid
gitGraph
    commit id: "chore: initial setup"
    branch feature/complaint-crud
    checkout feature/complaint-crud
    commit id: "feat(complaint): add entity and repository"
    commit id: "feat(complaint): add create and list endpoints"
    checkout main
    merge feature/complaint-crud
    branch feature/status-workflow
    checkout feature/status-workflow
    commit id: "feat(complaint): add status transitions"
    commit id: "test(complaint): cover invalid transitions"
    checkout main
    merge feature/status-workflow tag: "v0.2.0"
```

| Branch | Purpose | Example |
|---|---|---|
| `main` | Production. Auto-deploys to Render and Vercel | — |
| `feature/<short-name>` | New feature | `feature/complaint-history` |
| `fix/<short-name>` | Bug fix | `fix/cors-preflight` |
| `docs/<short-name>` | Documentation only | `docs/api-examples` |
| `chore/<short-name>` | Build, config, dependencies | `chore/dockerfile` |
| `refactor/<short-name>` | Code change without behaviour change | `refactor/complaint-mapper` |
| `test/<short-name>` | Tests only | `test/complaint-service` |

Rules:
- Branch names are lowercase `kebab-case`.
- Never commit directly to `main`; open a pull request even when working alone. It creates a visible review trail.
- Delete the branch after merging.

## 3. Commit messages — Conventional Commits

Format:
```
<type>(<scope>): <short summary in imperative mood>

<optional body: what and why, wrapped at ~72 chars>

<optional footer: Closes #12>
```

| Type | Use for |
|---|---|
| `feat` | A new feature |
| `fix` | A bug fix |
| `docs` | Documentation |
| `style` | Formatting only (no logic change) |
| `refactor` | Restructuring without behaviour change |
| `test` | Adding or fixing tests |
| `chore` | Build, dependencies, tooling |
| `ci` | CI configuration |
| `perf` | Performance improvement |

Scopes: `complaint`, `user`, `department`, `category`, `dashboard`, `common`, `ui`, `api`, `deps`, `docker`, `db`.

**Good examples**
```
feat(complaint): add PATCH /complaints/{id}/status endpoint
fix(api): return 409 instead of 500 for duplicate email
test(complaint): cover all invalid status transitions
docs: add ER diagram to database design
chore(docker): add multi-stage Dockerfile for backend
feat(ui): show history timeline on complaint detail page
ci: build frontend and backend on pull requests
```

**Avoid**
```
update
fixed bug
final changes
asdf
```

Rules:
- Summary ≤ 72 characters, imperative ("add", not "added"), no period at the end.
- One logical change per commit. Commit small and often.
- Reference issues in the footer: `Closes #7`.

## 4. Pull requests

`.github/pull_request_template.md`:

```markdown
## What
<!-- One or two sentences: what does this PR change? -->

## Why
<!-- The problem or requirement (link FR-xx from docs/02-srs.md or an issue) -->

## How to test
1.
2.

## Screenshots
<!-- UI changes only -->

## Checklist
- [ ] Builds locally and CI is green
- [ ] Tests added or updated
- [ ] Swagger / docs updated if the API changed
- [ ] No secrets or `.env` committed
```

Merge with **Squash and merge** so each feature becomes one clean commit on `main`, titled with a Conventional Commit message.

## 5. Issues and project board

- Create one GitHub Issue per feature or requirement (e.g. "FR-10 Assign complaint to staff").
- Labels: `backend`, `frontend`, `docs`, `bug`, `enhancement`, `good first issue`.
- Optional: a GitHub Project board with columns **Todo → In progress → Done**. It shows planning skills to interviewers.

## 6. Versioning and releases

Semantic Versioning `MAJOR.MINOR.PATCH`:

| Version | Milestone |
|---|---|
| `v0.1.0` | Backend skeleton: entities, CRUD for departments/categories/users |
| `v0.2.0` | Complaints: create, list, filter, details |
| `v0.3.0` | Workflow: assign, status changes, history |
| `v0.4.0` | Frontend: all pages connected to the API |
| `v1.0.0` | Deployed live, tests and docs complete |

```bash
git tag -a v1.0.0 -m "CampusFix v1.0.0 - first public release"
git push origin v1.0.0
```

Then create a GitHub Release from the tag with short release notes (Added / Changed / Fixed).

## 7. `.gitignore` essentials

```gitignore
# Environment
.env
.env.local
.env.*.local

# Java / Maven
backend/target/
*.class
*.log

# Node
frontend/node_modules/
frontend/dist/

# IDE / OS
.idea/
*.iml
.vscode/
.DS_Store
Thumbs.db
```

Never commit `.env` files, database passwords, or `target/` and `node_modules/` folders. If a secret is committed by mistake, **rotate it immediately** (change the password in Neon), because deleting the file does not remove it from Git history.

## 8. Learning log

Update `LEARNING-LOG.md` after each work session: what you built, what you learned, what problem you hit and how you solved it. It is great raw material for interview stories ("Tell me about a bug you fixed").
