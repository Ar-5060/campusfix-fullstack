# CampusFix · Frontend

React UI for the CampusFix campus service desk.

**Stack:** React 19 · Vite · React Router 7 · Tailwind CSS 4 · Axios · lucide-react

## Run locally

```bash
# 1. Backend must be running on http://localhost:8080
# 2. Then:
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 and pick a demo account (student, staff or admin).

To point at another backend, copy `.env.example` to `.env` and set `VITE_API_BASE_URL`.

## Scripts

| Command | What it does |
| --- | --- |
| `npm run dev` | Dev server with hot reload on port 5173 |
| `npm run build` | Production build into `dist/` |
| `npm run preview` | Serve the production build locally |
| `npm run lint` | Lint with oxlint |

## Folder layout

```
src/
  api/          axios client (adds X-User-Id, normalizes errors) and endpoint functions
  context/      CurrentUserContext (demo login, stored in localStorage)
  components/
    ui/         Button, Field, Badges, Card, Modal, Pagination, Avatar, Feedback
    layout/     AppLayout (sidebar + top bar), Logo
    complaints/ ComplaintTable, ComplaintForm, ComplaintActions, HistoryTimeline
    Guards.jsx  RequireUser, RequireRole (UX only, the backend enforces the real rules)
  pages/        ChooseUser, Dashboard, complaints/*, admin/*, NotFound
  utils/        status/priority/role metadata, date formatting (Asia/Dhaka)
```

## Design notes

- Navy and green palette with a "Smart City Campus" feel, inspired by campus life at Daffodil International University. It is a student portfolio project, not an official university system.
- Action buttons on a complaint come from the backend's `allowedActions`, so the UI never shows a button the API would reject.
- List filters live in the URL (`?status=OPEN&priority=HIGH`), so a filtered view can be bookmarked or shared.
