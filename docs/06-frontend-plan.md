# 06 · Frontend Plan

**Stack:** React 18+ with Vite, React Router, Axios, Tailwind CSS
**Language:** JavaScript (JSX). TypeScript is a later upgrade.
**Dev server:** `http://localhost:5173`

---

## 1. Goals

- Keep it **simple and readable**: function components, `useState`, `useEffect`, props. One small React Context for the acting user.
- **Backend decides, frontend displays:** which buttons appear on a complaint comes from `allowedActions` in the API response, so workflow rules are not duplicated in JavaScript.
- Consistent look: same badge colours, same buttons, same form layout everywhere.
- Every page handles **loading**, **empty** and **error** states.

---

## 2. Pages and routes

| Route | Page component | Who | Purpose |
|---|---|---|---|
| `/choose-user` | `ChooseUserPage` | Everyone | Demo identity: pick a user, grouped by role |
| `/` | `DashboardPage` | All roles | Summary cards, counts by status/priority, recent complaints |
| `/complaints` | `ComplaintListPage` | All roles | Table with filters, search, pagination. Title changes by role: "My complaints", "Assigned to me", "All complaints" |
| `/complaints/new` | `ComplaintCreatePage` | STUDENT | New complaint form |
| `/complaints/:id` | `ComplaintDetailPage` | All roles | Details, action buttons, history timeline |
| `/complaints/:id/edit` | `ComplaintEditPage` | STUDENT (owner, OPEN) | Edit form (reuses `ComplaintForm`) |
| `/admin/users` | `UsersPage` | ADMIN | List, create, edit, deactivate users |
| `/admin/departments` | `DepartmentsPage` | ADMIN | CRUD departments |
| `/admin/categories` | `CategoriesPage` | ADMIN | CRUD categories |
| `*` | `NotFoundPage` | Everyone | 404 page |

### Route guards
- `RequireUser`: if no user is chosen, redirect to `/choose-user`.
- `RequireRole roles={['ADMIN']}`: shows a "Not allowed" message for other roles.

These are **UX guards only**. Real enforcement is on the backend.

```jsx
// App.jsx (sketch)
<Routes>
  <Route path="/choose-user" element={<ChooseUserPage />} />
  <Route element={<RequireUser><AppLayout /></RequireUser>}>
    <Route index element={<DashboardPage />} />
    <Route path="complaints" element={<ComplaintListPage />} />
    <Route path="complaints/new" element={<RequireRole roles={['STUDENT']}><ComplaintCreatePage /></RequireRole>} />
    <Route path="complaints/:id" element={<ComplaintDetailPage />} />
    <Route path="complaints/:id/edit" element={<RequireRole roles={['STUDENT']}><ComplaintEditPage /></RequireRole>} />
    <Route path="admin" element={<RequireRole roles={['ADMIN']}><Outlet /></RequireRole>}>
      <Route path="users" element={<UsersPage />} />
      <Route path="departments" element={<DepartmentsPage />} />
      <Route path="categories" element={<CategoriesPage />} />
    </Route>
  </Route>
  <Route path="*" element={<NotFoundPage />} />
</Routes>
```

---

## 3. Navigation by role

| Menu item | STUDENT | STAFF | ADMIN |
|---|:---:|:---:|:---:|
| Dashboard | ✅ | ✅ | ✅ |
| My complaints / Assigned to me / All complaints | ✅ | ✅ | ✅ |
| New complaint (button) | ✅ | | |
| Users, Departments, Categories | | | ✅ |
| "Switch user" (top-right, shows name + role badge) | ✅ | ✅ | ✅ |

---

## 4. Folder structure

```
frontend/
├── index.html
├── package.json
├── vite.config.js
├── tailwind.config.js        # (or Tailwind v4 via @tailwindcss/vite)
├── vercel.json               # SPA rewrite
├── .env.example              # VITE_API_BASE_URL=http://localhost:8080/api/v1
└── src/
    ├── main.jsx              # ReactDOM + BrowserRouter + CurrentUserProvider
    ├── App.jsx               # routes
    ├── index.css             # Tailwind directives
    │
    ├── api/
    │   ├── axiosClient.js    # baseURL, X-User-Id interceptor, error normaliser
    │   ├── complaintsApi.js
    │   ├── usersApi.js
    │   ├── departmentsApi.js
    │   ├── categoriesApi.js
    │   └── dashboardApi.js
    │
    ├── context/
    │   └── CurrentUserContext.jsx   # user + setUser, persisted in localStorage
    │
    ├── components/
    │   ├── layout/   AppLayout.jsx  Navbar.jsx  Sidebar.jsx
    │   ├── ui/       Button.jsx  Input.jsx  Select.jsx  TextArea.jsx  Modal.jsx
    │   │             Spinner.jsx  EmptyState.jsx  ErrorAlert.jsx  Pagination.jsx
    │   ├── badges/   StatusBadge.jsx  PriorityBadge.jsx  RoleBadge.jsx
    │   ├── complaints/
    │   │             ComplaintForm.jsx  ComplaintTable.jsx  ComplaintFilters.jsx
    │   │             ComplaintActions.jsx  HistoryTimeline.jsx
    │   │             AssignModal.jsx  StatusNoteModal.jsx
    │   ├── dashboard/ StatCard.jsx  StatusBreakdown.jsx
    │   └── guards/   RequireUser.jsx  RequireRole.jsx
    │
    ├── pages/
    │   ├── ChooseUserPage.jsx  DashboardPage.jsx  NotFoundPage.jsx
    │   ├── complaints/ ComplaintListPage.jsx  ComplaintCreatePage.jsx
    │   │               ComplaintDetailPage.jsx  ComplaintEditPage.jsx
    │   └── admin/      UsersPage.jsx  DepartmentsPage.jsx  CategoriesPage.jsx
    │
    └── utils/
        ├── constants.js      # STATUS_LABELS, STATUS_COLORS, PRIORITIES
        └── format.js         # formatDate (Asia/Dhaka), timeAgo
```

---

## 5. Component plan

| Component | Props | Responsibility |
|---|---|---|
| `AppLayout` | — | Navbar + sidebar + `<Outlet />` |
| `StatusBadge` | `status` | Coloured pill using `STATUS_COLORS` |
| `PriorityBadge` | `priority` | Coloured pill |
| `ComplaintForm` | `initialValues`, `onSubmit`, `submitting`, `serverErrors` | Controlled form, client-side checks, shows field errors from API |
| `ComplaintFilters` | `value`, `onChange` | Status, priority, category, department selects + search box |
| `ComplaintTable` | `items`, `onRowClick` | Responsive table (cards on mobile) |
| `Pagination` | `page`, `totalPages`, `onPageChange` | Prev/next + page numbers |
| `ComplaintActions` | `complaint`, `onChanged` | Renders buttons from `complaint.allowedActions`; opens modals |
| `AssignModal` | `open`, `onClose`, `onConfirm` | Loads active staff, choose one, optional note |
| `StatusNoteModal` | `open`, `title`, `noteRequired`, `onConfirm` | Asks for note when resolving, rejecting or reopening |
| `HistoryTimeline` | `entries` | Vertical timeline: icon, "Rahim Uddin moved ASSIGNED → IN_PROGRESS", note, time |
| `StatCard` | `label`, `value`, `color` | Dashboard number card |
| `EmptyState` | `title`, `message`, `action` | Friendly "nothing here" message |
| `ErrorAlert` | `error` | Shows `error.message` from the API error format |

### Action button mapping

| `allowedActions` value | Button | Calls |
|---|---|---|
| `EDIT` | Edit | navigate to `/complaints/:id/edit` |
| `CANCEL` | Cancel complaint | `PATCH /status` `REJECTED` + note |
| `ASSIGN` / `REASSIGN` | Assign / Reassign | `PATCH /assign` |
| `START` | Start work | `PATCH /status` `IN_PROGRESS` |
| `RESOLVE` | Mark resolved | `PATCH /status` `RESOLVED` + note |
| `CLOSE` | Close | `PATCH /status` `CLOSED` |
| `REOPEN` | Not fixed, reopen | `PATCH /status` `IN_PROGRESS` + note |
| `REJECT` | Reject | `PATCH /status` `REJECTED` + note |

---

## 6. State management

| State | Where it lives | Why |
|---|---|---|
| Acting user | `CurrentUserContext` + `localStorage` | Needed by navbar, guards and Axios on every page |
| Page data (lists, details) | `useState` inside the page, loaded in `useEffect` | Simple; each page owns its data |
| Filters and page number | URL query string (`useSearchParams`) | Refresh and back button keep the filters; links are shareable |
| Form values | `useState` in `ComplaintForm` | Controlled inputs |

No Redux or React Query in Project 1. React Query is a good upgrade later for caching and refetching.

### Data-loading pattern (used on every page)

```jsx
const [data, setData] = useState(null);
const [loading, setLoading] = useState(true);
const [error, setError] = useState(null);

useEffect(() => {
  let ignore = false;
  setLoading(true);
  complaintsApi.list(filters)
    .then(res => { if (!ignore) setData(res); })
    .catch(err => { if (!ignore) setError(err); })
    .finally(() => { if (!ignore) setLoading(false); });
  return () => { ignore = true; };   // avoids setting state after unmount / stale responses
}, [filters]);
```

---

## 7. API layer

```js
// src/api/axiosClient.js
import axios from 'axios';

const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
  timeout: 60000, // free-tier backend may need time to wake up
});

client.interceptors.request.use((config) => {
  const user = JSON.parse(localStorage.getItem('campusfix.user') || 'null');
  if (user) config.headers['X-User-Id'] = user.id;
  return config;
});

client.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const api = err.response?.data;
    return Promise.reject({
      status: err.response?.status ?? 0,
      code: api?.code ?? 'NETWORK_ERROR',
      message: api?.message ?? 'Cannot reach the server. Please try again.',
      fieldErrors: api?.fieldErrors ?? [],
    });
  }
);

export default client;
```

```js
// src/api/complaintsApi.js
import client from './axiosClient';

export const complaintsApi = {
  list:         (params)          => client.get('/complaints', { params }),
  get:          (id)              => client.get(`/complaints/${id}`),
  create:       (body)            => client.post('/complaints', body),
  update:       (id, body)        => client.put(`/complaints/${id}`, body),
  assign:       (id, body)        => client.patch(`/complaints/${id}/assign`, body),
  changeStatus: (id, body)        => client.patch(`/complaints/${id}/status`, body),
  history:      (id)              => client.get(`/complaints/${id}/history`),
};
```

Because every error has the same shape, forms can map `fieldErrors` straight onto inputs, and every page can show `error.message` in `ErrorAlert`.

---

## 8. UI guidelines (Tailwind)

### Status colours
| Status | Badge classes |
|---|---|
| `OPEN` | `bg-blue-100 text-blue-800` |
| `ASSIGNED` | `bg-indigo-100 text-indigo-800` |
| `IN_PROGRESS` | `bg-amber-100 text-amber-800` |
| `RESOLVED` | `bg-green-100 text-green-800` |
| `CLOSED` | `bg-gray-200 text-gray-700` |
| `REJECTED` | `bg-red-100 text-red-800` |

### Priority colours
| Priority | Badge classes |
|---|---|
| `LOW` | `bg-slate-100 text-slate-700` |
| `MEDIUM` | `bg-sky-100 text-sky-800` |
| `HIGH` | `bg-orange-100 text-orange-800` |
| `URGENT` | `bg-red-600 text-white` |

### Rules
- Status is never shown by colour alone: the badge always has text (accessibility).
- Primary button: `bg-indigo-600 hover:bg-indigo-700 text-white`; destructive: red; secondary: white with border.
- Buttons show a spinner and are disabled while a request is in flight (prevents double submit).
- Dates show in local time (`Asia/Dhaka`) like "2 Dec 2026, 4:15 PM", with "3 hours ago" in history.
- Tables become stacked cards below the `md` breakpoint.
- Every input has a `<label>`; errors appear under the field in red.
- First load on the live site may take up to a minute (free backend waking up). Show "Waking up the server…" if a request takes more than 3 seconds.

---

## 9. Wireframes (text)

**Complaint detail**
```
┌──────────────────────────────────────────────────────────────┐
│ ← Back   CF-2026-00042                  [IN_PROGRESS] [HIGH] │
│ AC not working in Room 304                                   │
│ Air Conditioning · SWE · Room 304, AB-4                      │
│ Reported by Nusrat Jahan · 2 Dec 2026, 4:15 PM               │
│ Assigned to Rahim Uddin                                      │
├──────────────────────────────────────────────────────────────┤
│ Description ...                                              │
├──────────────────────────────────────────────────────────────┤
│ Actions:  [Mark resolved]  [Reassign]                        │
├──────────────────────────────────────────────────────────────┤
│ History                                                      │
│  ● Created by Nusrat Jahan                    4:15 PM        │
│  ● Admin Office assigned to Rahim Uddin       5:02 PM        │
│    "Electrical team, please check..."                        │
│  ● Rahim Uddin started work                   5:30 PM        │
└──────────────────────────────────────────────────────────────┘
```

**Dashboard**
```
┌─────────┬─────────┬─────────────┬──────────┬────────┬──────────┐
│ Open 8  │Assigned6│In progress 5│Resolved 7│Closed 9│Rejected 2│
└─────────┴─────────┴─────────────┴──────────┴────────┴──────────┘
 By priority:  LOW ▇▇ 6   MEDIUM ▇▇▇▇ 14   HIGH ▇▇▇ 12   URGENT ▇ 5
 Recently updated:  CF-2026-00042  AC not working ...  [ASSIGNED]
```

---

## 10. Screens to capture for the README

Save in `screenshots/` (PNG, around 1280 px wide):

1. `choose-user.png`
2. `dashboard-admin.png`
3. `complaint-list.png` (with filters visible)
4. `complaint-create.png` (with a validation error shown)
5. `complaint-detail.png` (with history timeline)
6. `assign-modal.png`
7. `swagger-ui.png`
8. `mobile-list.png` (narrow view)
