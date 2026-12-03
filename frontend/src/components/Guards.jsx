import { ShieldAlert } from 'lucide-react'
import { Navigate, useLocation } from 'react-router-dom'
import { useCurrentUser } from '../context/CurrentUserContext'
import { EmptyState } from './ui/Feedback'

/** UX guards only. The backend enforces the real rules (401/403). */
export function RequireUser({ children }) {
  const { user } = useCurrentUser()
  const location = useLocation()
  if (!user) return <Navigate to="/choose-user" replace state={{ from: location }} />
  return children
}

export function RequireRole({ roles, children }) {
  const { user } = useCurrentUser()
  if (!roles.includes(user.role)) {
    return <EmptyState icon={ShieldAlert} title="Not allowed" message="Your role cannot open this page. Switch user from the sidebar to try another role." />
  }
  return children
}
