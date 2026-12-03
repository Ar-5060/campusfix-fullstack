import { ArrowLeft, Building2, CalendarClock, CheckCircle2, MapPin, Tag, UserRound, Wrench } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { complaintsApi } from '../../api'
import ComplaintActions from '../../components/complaints/ComplaintActions'
import HistoryTimeline from '../../components/complaints/HistoryTimeline'
import Avatar from '../../components/ui/Avatar'
import { PriorityBadge, StatusBadge } from '../../components/ui/Badges'
import { Card, CardHeader } from '../../components/ui/Card'
import { ErrorAlert, Spinner } from '../../components/ui/Feedback'
import { STATUS_META } from '../../utils/constants'
import { formatDate } from '../../utils/format'

const FLOW = ['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED']

function Progress({ status }) {
  if (status === 'REJECTED') {
    return <div className="rounded-lg bg-rose-50 px-4 py-3 text-sm text-rose-700 ring-1 ring-rose-100">This complaint was rejected or cancelled. See the history for the reason.</div>
  }
  const current = FLOW.indexOf(status)
  return (
    <ol className="grid grid-cols-5 gap-2">
      {FLOW.map((s, i) => (
        <li key={s}>
          <div className={`h-1.5 rounded-full ${i <= current ? STATUS_META[status].bar : 'bg-slate-200'}`} />
          <p className={`mt-2 text-[11px] font-medium sm:text-xs ${i <= current ? 'text-slate-800' : 'text-slate-400'}`}>{STATUS_META[s].label}</p>
        </li>
      ))}
    </ol>
  )
}

function Info({ icon: Icon, label, children }) {
  return (
    <div className="flex gap-3">
      <Icon className="mt-0.5 size-4 shrink-0 text-slate-400" />
      <div className="min-w-0">
        <dt className="text-xs font-medium text-slate-500">{label}</dt>
        <dd className="mt-0.5 text-sm text-slate-900">{children}</dd>
      </div>
    </div>
  )
}

export default function ComplaintDetailPage() {
  const { id } = useParams()
  const location = useLocation()
  const [complaint, setComplaint] = useState(null)
  const [history, setHistory] = useState([])
  const [error, setError] = useState(null)

  const load = () => {
    setError(null)
    Promise.all([complaintsApi.get(id), complaintsApi.history(id)])
      .then(([c, h]) => { setComplaint(c); setHistory(h) })
      .catch(setError)
  }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(load, [id])

  if (error) return <><BackLink /><ErrorAlert error={error} /></>
  if (!complaint) return <Spinner />

  return (
    <div className="animate-fade-in">
      <BackLink />

      {location.state?.justCreated && (
        <div className="mb-5 flex items-center gap-3 rounded-xl bg-emerald-50 px-4 py-3 text-sm text-emerald-800 ring-1 ring-emerald-200">
          <CheckCircle2 className="size-5 shrink-0" />
          <span>Complaint submitted. Your ticket number is <b className="font-mono">{complaint.ticketNo}</b>. The facilities office will assign it soon.</span>
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <Card className="p-6">
            <div className="flex flex-wrap items-center gap-2">
              <span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-xs font-semibold text-slate-600">{complaint.ticketNo}</span>
              <StatusBadge status={complaint.status} />
              <PriorityBadge priority={complaint.priority} />
            </div>
            <h1 className="mt-3 text-2xl font-bold tracking-tight text-slate-900">{complaint.title}</h1>
            <p className="mt-3 whitespace-pre-line text-[15px] leading-relaxed text-slate-600">{complaint.description}</p>

            <div className="mt-6"><Progress status={complaint.status} /></div>

            {complaint.resolutionNote && (
              <div className="mt-6 rounded-lg bg-emerald-50 p-4 ring-1 ring-emerald-100">
                <p className="text-xs font-semibold uppercase tracking-wider text-emerald-700">Resolution</p>
                <p className="mt-1 text-sm text-emerald-900">{complaint.resolutionNote}</p>
              </div>
            )}

            <div className="mt-6 border-t border-slate-100 pt-5">
              <p className="mb-3 text-xs font-semibold uppercase tracking-wider text-slate-500">Actions</p>
              <ComplaintActions complaint={complaint} onChanged={(c) => { setComplaint(c); complaintsApi.history(id).then(setHistory) }} />
            </div>
          </Card>

          <Card>
            <CardHeader title="Activity" subtitle="Every change, who made it and why" />
            <HistoryTimeline entries={history} />
          </Card>
        </div>

        <Card className="h-fit p-5">
          <dl className="space-y-4">
            <Info icon={MapPin} label="Location">{complaint.location}</Info>
            <Info icon={Tag} label="Category">{complaint.category?.name}</Info>
            <Info icon={Building2} label="Department">{complaint.department?.name} ({complaint.department?.code})</Info>
            <Info icon={UserRound} label="Reported by">
              <span className="flex items-center gap-2"><Avatar name={complaint.createdBy?.fullName} size="sm" /> {complaint.createdBy?.fullName}</span>
            </Info>
            <Info icon={Wrench} label="Assigned to">
              {complaint.assignedTo
                ? <span className="flex items-center gap-2"><Avatar name={complaint.assignedTo.fullName} size="sm" /> {complaint.assignedTo.fullName}</span>
                : <span className="text-slate-400">Not assigned yet</span>}
            </Info>
            <Info icon={CalendarClock} label="Reported">{formatDate(complaint.createdAt)}</Info>
            <Info icon={CalendarClock} label="Last update">{formatDate(complaint.updatedAt)}</Info>
            {complaint.resolvedAt && <Info icon={CheckCircle2} label="Resolved">{formatDate(complaint.resolvedAt)}</Info>}
          </dl>
        </Card>
      </div>
    </div>
  )
}

function BackLink() {
  return (
    <Link to="/complaints" className="mb-4 inline-flex items-center gap-1.5 text-sm font-medium text-slate-500 hover:text-slate-800">
      <ArrowLeft className="size-4" /> Back to complaints
    </Link>
  )
}
