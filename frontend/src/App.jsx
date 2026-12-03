import { Route, Routes } from 'react-router-dom'
import { RequireRole, RequireUser } from './components/Guards'
import AppLayout from './components/layout/AppLayout'
import CategoriesPage from './pages/admin/CategoriesPage'
import DepartmentsPage from './pages/admin/DepartmentsPage'
import UsersPage from './pages/admin/UsersPage'
import ChooseUserPage from './pages/ChooseUserPage'
import ComplaintCreatePage from './pages/complaints/ComplaintCreatePage'
import ComplaintDetailPage from './pages/complaints/ComplaintDetailPage'
import ComplaintEditPage from './pages/complaints/ComplaintEditPage'
import ComplaintListPage from './pages/complaints/ComplaintListPage'
import DashboardPage from './pages/DashboardPage'
import NotFoundPage from './pages/NotFoundPage'

export default function App() {
  return (
    <Routes>
      <Route path="/choose-user" element={<ChooseUserPage />} />
      <Route element={<RequireUser><AppLayout /></RequireUser>}>
        <Route index element={<DashboardPage />} />
        <Route path="complaints" element={<ComplaintListPage />} />
        <Route path="complaints/new" element={<RequireRole roles={['STUDENT']}><ComplaintCreatePage /></RequireRole>} />
        <Route path="complaints/:id" element={<ComplaintDetailPage />} />
        <Route path="complaints/:id/edit" element={<RequireRole roles={['STUDENT']}><ComplaintEditPage /></RequireRole>} />
        <Route path="admin/users" element={<RequireRole roles={['ADMIN']}><UsersPage /></RequireRole>} />
        <Route path="admin/departments" element={<RequireRole roles={['ADMIN']}><DepartmentsPage /></RequireRole>} />
        <Route path="admin/categories" element={<RequireRole roles={['ADMIN']}><CategoriesPage /></RequireRole>} />
      </Route>
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
