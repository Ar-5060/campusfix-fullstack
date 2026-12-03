import { ArrowRight, CheckCircle2, ClipboardList, History, ShieldCheck, Wrench } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { usersApi } from '../api'
import Logo from '../components/layout/Logo'
import Avatar from '../components/ui/Avatar'
import { RoleBadge } from '../components/ui/Badges'
import { ErrorAlert, Spinner } from '../components/ui/Feedback'
import { useCurrentUser } from '../context/CurrentUserContext'

const ROLE_INFO = {
  STUDENT: { title: 'Students', text: 'Report a problem and follow it until it is fixed.' },
  STAFF: { title: 'Maintenance & IT staff', text: 'See your assigned jobs, start work and resolve them.' },
  ADMIN: { title: 'Facilities office', text: 'Assign complaints, manage users, departments and categories.' },
}

const FEATURES = [
  { icon: ClipboardList, text: 'Report broken ACs, projectors, taps or Wi-Fi in under a minute' },
  { icon: Wrench, text: 'Admins assign the right technician, staff update progress' },
  { icon: History, text: 'Every status change is recorded with who, when and why' },
]

export default function ChooseUserPage() {
  const { setUser } = useCurrentUser()
  const navigate = useNavigate()
  const location = useLocation()
  const [users, setUsers] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    usersApi.list({ active: true })
      .then(setUsers)
      .catch(setError)
      .finally(() => setLoading(false))
  }, [])

  const choose = (u) => {
    setUser(u)
    navigate(location.state?.from?.pathname ?? '/', { replace: true })
  }

  return (
    <div className="grid min-h-full lg:grid-cols-[1.05fr_1fr]">
      {/* Left: campus hero */}
      <section className="relative hidden overflow-hidden bg-brand-900 px-12 py-10 text-white lg:flex lg:flex-col">
        <div className="pointer-events-none absolute -right-24 -top-24 size-96 rounded-full bg-accent-500/20 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-32 -left-16 size-96 rounded-full bg-brand-500/30 blur-3xl" />
        <svg className="pointer-events-none absolute inset-0 h-full w-full opacity-[0.07]" aria-hidden="true">
          <defs><pattern id="grid" width="32" height="32" patternUnits="userSpaceOnUse"><path d="M32 0H0v32" fill="none" stroke="white" /></pattern></defs>
          <rect width="100%" height="100%" fill="url(#grid)" />
        </svg>

        <div className="relative"><Logo light /></div>

        <div className="relative my-auto max-w-lg">
          <p className="mb-4 inline-flex items-center gap-2 rounded-full bg-white/10 px-3 py-1 text-xs font-medium text-brand-100 ring-1 ring-white/15">
            <span className="size-1.5 rounded-full bg-accent-400" /> Daffodil Smart City, Ashulia · Campus life inspired
          </p>
          <h1 className="text-4xl font-extrabold leading-tight tracking-tight">
            A broken AC in Room 304? <span className="text-accent-400">Report it. Track it. Get it fixed.</span>
          </h1>
          <p className="mt-4 text-base leading-relaxed text-brand-200">
            CampusFix brings students, technicians and the facilities office onto one service desk,
            so no complaint gets lost between a classroom and the maintenance team.
          </p>
          <ul className="mt-8 space-y-3">
            {FEATURES.map(({ icon: Icon, text }) => (
              <li key={text} className="flex items-start gap-3 text-sm text-brand-100">
                <span className="mt-0.5 rounded-md bg-white/10 p-1.5"><Icon className="size-4 text-accent-400" /></span>
                {text}
              </li>
            ))}
          </ul>
        </div>

        <p className="relative text-xs text-brand-300">
          Student portfolio project · Not an official Daffodil International University system
        </p>
      </section>

      {/* Right: choose a demo user */}
      <section className="flex flex-col justify-center px-6 py-10 sm:px-12">
        <div className="mx-auto w-full max-w-md">
          <div className="mb-8 lg:hidden"><Logo /></div>
          <h2 className="text-2xl font-bold tracking-tight text-slate-900">Welcome to CampusFix</h2>
          <p className="mt-1.5 text-sm text-slate-500">Choose a demo account to continue. Each role sees a different view.</p>

          <div className="mt-4 flex items-start gap-2 rounded-lg bg-amber-50 p-3 text-xs text-amber-800 ring-1 ring-amber-200">
            <ShieldCheck className="mt-px size-4 shrink-0" />
            Demo login without passwords. Secure sign-in with JWT is planned for the next version.
          </div>

          {loading && <Spinner label="Loading accounts… (the server may take a moment to wake up)" />}
          <ErrorAlert error={error} className="mt-6" />

          {!loading && !error && (
            <div className="mt-6 space-y-6">
              {['STUDENT', 'STAFF', 'ADMIN'].map((role) => {
                const group = users.filter((u) => u.role === role)
                if (!group.length) return null
                return (
                  <div key={role}>
                    <div className="mb-2 flex items-baseline justify-between">
                      <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500">{ROLE_INFO[role].title}</h3>
                    </div>
                    <p className="mb-2.5 text-xs text-slate-400">{ROLE_INFO[role].text}</p>
                    <div className="space-y-2">
                      {group.map((u) => (
                        <button
                          key={u.id} onClick={() => choose(u)}
                          className="group flex w-full items-center gap-3 rounded-xl bg-white p-3 text-left shadow-sm ring-1 ring-slate-200 transition hover:-translate-y-px hover:shadow-md hover:ring-brand-300"
                        >
                          <Avatar name={u.fullName} />
                          <div className="min-w-0 flex-1">
                            <p className="truncate text-sm font-semibold text-slate-900">{u.fullName}</p>
                            <p className="truncate text-xs text-slate-500">
                              {u.universityId} · {u.department?.code ?? '—'}
                            </p>
                          </div>
                          <RoleBadge role={u.role} />
                          <ArrowRight className="size-4 text-slate-300 transition group-hover:translate-x-0.5 group-hover:text-brand-600" />
                        </button>
                      ))}
                    </div>
                  </div>
                )
              })}
            </div>
          )}

          <p className="mt-8 flex items-center gap-1.5 text-xs text-slate-400">
            <CheckCircle2 className="size-3.5 text-accent-600" /> Spring Boot · React · PostgreSQL
          </p>
        </div>
      </section>
    </div>
  )
}
