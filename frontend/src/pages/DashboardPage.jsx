import { AlertOctagon, CheckCircle2, CircleDot, Clock3, Inbox, PlusCircle, Wrench } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { dashboardApi } from '../api'
import ComplaintTable from '../components/complaints/ComplaintTable'
import Button from '../components/ui/Button'
import { Card, CardHeader, PageHeader } from '../components/ui/Card'
import { EmptyState, ErrorAlert, Spinner } from '../components/ui/Feedback'
import { useCurrentUser } from '../context/CurrentUserContext'
import { PRIORITIES, PRIORITY_META, STATUSES, STATUS_META } from '../utils/constants'

function greeting() {
  const h = Number(new Intl.DateTimeFormat('en-GB', { hour: 'numeric', hour12: false, timeZone: 'Asia/Dhaka' }).format(new Date()))
  return h < 12 ? 'Good morning' : h < 17 ? 'Good afternoon' : 'Good evening'
}

const SUBTITLE = {
  STUDENT: 'Here is what is happening with the problems you reported.',
  STAFF: 'Your maintenance queue for today.',
  ADMIN: 'Campus-wide overview of all service requests.',
}

function StatCard({ label, value, icon: Icon, tone, hint, to }) {
  return (
    <Link to={to} className="group rounded-xl bg-white p-5 shadow-sm ring-1 ring-slate-200/80 transition hover:-translate-y-px hover:shadow-md">
      <div className="flex items-start justify-between">
        <p className="text-sm font-medium text-slate-500">{label}</p>
        <span className={`rounded-lg p-2 ${tone}`}><Icon className="size-4" /></span>
      </div>
      <p className="mt-3 text-3xl font-bold tracking-tight text-slate-900">{value}</p>
      <p className="mt-1 text-xs text-slate-500">{hint}</p>
    </Link>
  )
}

export default function DashboardPage() {
  const { user } = useCurrentUser()
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    let ignore = false
    dashboardApi.summary()
      .then((d) => !ignore && setData(d))
      .catch((e) => !ignore && setError(e))
    return () => { ignore = true }
  }, [])

  const firstName = user.fullName.split(' ')[0]

  return (
    <div className="animate-fade-in">
      <PageHeader
        eyebrow="Dashboard"
        title={`${greeting()}, ${firstName}`}
        subtitle={SUBTITLE[user.role]}
        actions={user.role === 'STUDENT' && (
          <Link to="/complaints/new"><Button icon={PlusCircle}>Report a problem</Button></Link>
        )}
      />

      <ErrorAlert error={error} />
      {!data && !error && <Spinner />}

      {data && (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard label="Total complaints" value={data.total} icon={Inbox} tone="bg-brand-50 text-brand-700" hint="All time" to="/complaints" />
            <StatCard label="Waiting" value={data.byStatus.OPEN + data.byStatus.ASSIGNED} icon={Clock3} tone="bg-sky-50 text-sky-700" hint="Open or assigned" to="/complaints?status=OPEN&status=ASSIGNED" />
            <StatCard label="In progress" value={data.byStatus.IN_PROGRESS} icon={Wrench} tone="bg-amber-50 text-amber-700" hint="Being worked on" to="/complaints?status=IN_PROGRESS" />
            <StatCard label="Resolved" value={data.byStatus.RESOLVED + data.byStatus.CLOSED} icon={CheckCircle2} tone="bg-emerald-50 text-emerald-700" hint="Resolved or closed" to="/complaints?status=RESOLVED&status=CLOSED" />
          </div>

          <div className="grid gap-6 lg:grid-cols-3">
            <Card className="lg:col-span-2">
              <CardHeader title="By status" subtitle="Where every complaint is in its lifecycle" />
              <div className="space-y-3.5 px-5 py-5">
                {STATUSES.map((s) => {
                  const count = data.byStatus[s]
                  const pct = data.total ? Math.round((count / data.total) * 100) : 0
                  return (
                    <Link key={s} to={`/complaints?status=${s}`} className="group grid grid-cols-[110px_1fr_48px] items-center gap-3 text-sm">
                      <span className="flex items-center gap-2 text-slate-600 group-hover:text-slate-900">
                        <span className={`size-2 rounded-full ${STATUS_META[s].dot}`} /> {STATUS_META[s].label}
                      </span>
                      <span className="h-2.5 overflow-hidden rounded-full bg-slate-100">
                        <span className={`block h-full rounded-full ${STATUS_META[s].bar} transition-all`} style={{ width: `${pct}%` }} />
                      </span>
                      <span className="text-right font-semibold tabular-nums text-slate-800">{count}</span>
                    </Link>
                  )
                })}
              </div>
            </Card>

            <Card>
              <CardHeader title="By priority" subtitle="How urgent the workload is" />
              <div className="grid grid-cols-2 gap-3 p-5">
                {PRIORITIES.map((p) => (
                  <Link key={p} to={`/complaints?priority=${p}`} className="rounded-lg bg-slate-50 p-3.5 ring-1 ring-slate-100 hover:ring-brand-200">
                    <div className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
                      {p === 'URGENT' ? <AlertOctagon className="size-3.5 text-rose-600" /> : <CircleDot className="size-3.5 text-slate-400" />}
                      {PRIORITY_META[p].label}
                    </div>
                    <p className={`mt-1 text-2xl font-bold tabular-nums ${p === 'URGENT' && data.byPriority[p] ? 'text-rose-600' : 'text-slate-900'}`}>
                      {data.byPriority[p]}
                    </p>
                  </Link>
                ))}
              </div>
            </Card>
          </div>

          <Card>
            <CardHeader
              title="Recently updated"
              subtitle="The latest movement across your complaints"
              action={<Link to="/complaints" className="text-sm font-semibold text-brand-700 hover:text-brand-900">View all →</Link>}
            />
            {data.recent.length
              ? <ComplaintTable items={data.recent} showReporter={user.role !== 'STUDENT'} showAssignee={user.role !== 'STAFF'} />
              : <EmptyState title="Nothing here yet" message={user.role === 'STUDENT' ? 'When you report a problem, it will show up here.' : 'No complaints to show.'} />}
          </Card>
        </div>
      )}
    </div>
  )
}
