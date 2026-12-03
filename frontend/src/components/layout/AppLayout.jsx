import { Building2, FolderKanban, LayoutDashboard, ListChecks, LogOut, Menu, PlusCircle, Tags, Users, X } from 'lucide-react'
import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useCurrentUser } from '../../context/CurrentUserContext'
import Avatar from '../ui/Avatar'
import { RoleBadge } from '../ui/Badges'
import Logo from './Logo'

function listLabel(role) {
  return { STUDENT: 'My complaints', STAFF: 'Assigned to me', ADMIN: 'All complaints' }[role]
}

function NavItem({ to, icon: Icon, children, end, onClick }) {
  return (
    <NavLink
      to={to} end={end} onClick={onClick}
      className={({ isActive }) =>
        `group flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition ${
          isActive ? 'bg-white/10 text-white' : 'text-brand-200 hover:bg-white/5 hover:text-white'
        }`}
    >
      {({ isActive }) => (
        <>
          <Icon className={`size-[18px] ${isActive ? 'text-accent-400' : 'text-brand-300 group-hover:text-white'}`} />
          {children}
        </>
      )}
    </NavLink>
  )
}

export default function AppLayout() {
  const { user, setUser } = useCurrentUser()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const close = () => setOpen(false)

  const switchUser = () => {
    setUser(null)
    navigate('/choose-user')
  }

  const sidebar = (
    <div className="flex h-full flex-col bg-brand-900 px-4 py-5">
      <div className="px-2"><Logo light /></div>

      <nav className="mt-8 flex-1 space-y-1">
        <p className="px-3 pb-2 text-[11px] font-semibold uppercase tracking-wider text-brand-400">Workspace</p>
        <NavItem to="/" end icon={LayoutDashboard} onClick={close}>Dashboard</NavItem>
        <NavItem to="/complaints" end icon={ListChecks} onClick={close}>{listLabel(user.role)}</NavItem>
        {user.role === 'STUDENT' && <NavItem to="/complaints/new" icon={PlusCircle} onClick={close}>New complaint</NavItem>}

        {user.role === 'ADMIN' && (
          <>
            <p className="px-3 pb-2 pt-6 text-[11px] font-semibold uppercase tracking-wider text-brand-400">Administration</p>
            <NavItem to="/admin/users" icon={Users} onClick={close}>Users</NavItem>
            <NavItem to="/admin/departments" icon={Building2} onClick={close}>Departments</NavItem>
            <NavItem to="/admin/categories" icon={Tags} onClick={close}>Categories</NavItem>
          </>
        )}
      </nav>

      <div className="rounded-xl bg-white/5 p-3 ring-1 ring-white/10">
        <div className="flex items-center gap-3">
          <Avatar name={user.fullName} />
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-semibold text-white">{user.fullName}</p>
            <p className="truncate text-xs text-brand-300">{user.department?.name ?? 'Campus Administration'}</p>
          </div>
        </div>
        <button onClick={switchUser} className="mt-3 flex w-full items-center justify-center gap-2 rounded-lg bg-white/10 px-3 py-1.5 text-xs font-semibold text-white hover:bg-white/15">
          <LogOut className="size-3.5" /> Switch user
        </button>
      </div>
    </div>
  )

  return (
    <div className="flex min-h-full">
      {/* Desktop sidebar */}
      <aside className="fixed inset-y-0 left-0 hidden w-64 lg:block">{sidebar}</aside>

      {/* Mobile sidebar */}
      {open && (
        <div className="fixed inset-0 z-40 lg:hidden">
          <div className="absolute inset-0 bg-slate-900/50" onClick={close} />
          <aside className="animate-fade-in relative h-full w-64">{sidebar}</aside>
          <button onClick={close} className="absolute left-[17rem] top-4 rounded-md bg-white p-1.5" aria-label="Close menu"><X className="size-5" /></button>
        </div>
      )}

      <div className="flex min-h-full flex-1 flex-col lg:pl-64">
        <header className="sticky top-0 z-30 flex h-16 items-center gap-4 border-b border-slate-200 bg-white/85 px-4 backdrop-blur sm:px-6 lg:px-8">
          <button className="rounded-md p-1.5 text-slate-600 hover:bg-slate-100 lg:hidden" onClick={() => setOpen(true)} aria-label="Open menu">
            <Menu className="size-5" />
          </button>
          <div className="hidden items-center gap-2 text-sm text-slate-500 sm:flex">
            <FolderKanban className="size-4 text-brand-600" />
            <span>Smart City Campus · Facilities &amp; Service Desk</span>
          </div>
          <div className="ml-auto flex items-center gap-3">
            <RoleBadge role={user.role} />
            <span className="hidden text-sm font-medium text-slate-700 sm:inline">{user.fullName}</span>
            <Avatar name={user.fullName} size="sm" />
          </div>
        </header>

        <main className="flex-1 px-4 py-6 sm:px-6 lg:px-8 lg:py-8">
          <div className="mx-auto max-w-7xl"><Outlet /></div>
        </main>

        <footer className="border-t border-slate-200 px-4 py-4 text-center text-xs text-slate-400 sm:px-6 lg:px-8">
          CampusFix · A student portfolio project inspired by campus life at Daffodil International University · Not an official university system
        </footer>
      </div>
    </div>
  )
}
