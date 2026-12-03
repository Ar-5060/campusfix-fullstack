import { CheckCircle2, CircleDot, PencilLine, PlayCircle, RotateCcw, UserPlus, XCircle } from 'lucide-react'
import { STATUS_META } from '../../utils/constants'
import { formatDate, timeAgo } from '../../utils/format'

function describe(h) {
  const who = h.changedBy?.fullName ?? 'Someone'
  switch (h.action) {
    case 'CREATED': return { icon: CircleDot, tone: 'bg-sky-100 text-sky-700', text: <><b>{who}</b> reported this complaint</> }
    case 'UPDATED': return { icon: PencilLine, tone: 'bg-slate-100 text-slate-600', text: <><b>{who}</b> edited the details</> }
    case 'ASSIGNED': return { icon: UserPlus, tone: 'bg-indigo-100 text-indigo-700', text: <><b>{who}</b> assigned it to <b>{h.assignee?.fullName}</b></> }
    case 'REASSIGNED': return { icon: UserPlus, tone: 'bg-indigo-100 text-indigo-700', text: <><b>{who}</b> reassigned it to <b>{h.assignee?.fullName}</b></> }
    default: {
      const to = STATUS_META[h.toStatus]?.label.toLowerCase()
      if (h.toStatus === 'RESOLVED') return { icon: CheckCircle2, tone: 'bg-emerald-100 text-emerald-700', text: <><b>{who}</b> marked it resolved</> }
      if (h.toStatus === 'CLOSED') return { icon: CheckCircle2, tone: 'bg-slate-200 text-slate-700', text: <><b>{who}</b> confirmed the fix and closed it</> }
      if (h.toStatus === 'REJECTED') return { icon: XCircle, tone: 'bg-rose-100 text-rose-700', text: <><b>{who}</b> {h.changedBy?.role === 'STUDENT' ? 'cancelled' : 'rejected'} it</> }
      if (h.fromStatus === 'RESOLVED') return { icon: RotateCcw, tone: 'bg-amber-100 text-amber-800', text: <><b>{who}</b> reopened it</> }
      if (h.toStatus === 'IN_PROGRESS') return { icon: PlayCircle, tone: 'bg-amber-100 text-amber-800', text: <><b>{who}</b> started working on it</> }
      return { icon: CircleDot, tone: 'bg-slate-100 text-slate-600', text: <><b>{who}</b> moved it to {to}</> }
    }
  }
}

export default function HistoryTimeline({ entries }) {
  return (
    <ol className="relative space-y-6 px-5 py-5">
      {entries.map((h, i) => {
        const { icon: Icon, tone, text } = describe(h)
        return (
          <li key={h.id} className="relative flex gap-3.5">
            {i < entries.length - 1 && <span className="absolute left-4 top-9 -bottom-6 w-px bg-slate-200" aria-hidden="true" />}
            <span className={`relative z-10 flex size-8 shrink-0 items-center justify-center rounded-full ring-4 ring-white ${tone}`}>
              <Icon className="size-4" />
            </span>
            <div className="min-w-0 flex-1 pt-1">
              <p className="text-sm text-slate-700 [&_b]:font-semibold [&_b]:text-slate-900">{text}</p>
              <p className="mt-0.5 text-xs text-slate-400" title={formatDate(h.changedAt)}>
                {formatDate(h.changedAt)} · {timeAgo(h.changedAt)}
              </p>
              {h.note && (
                <blockquote className="mt-2 rounded-lg bg-slate-50 px-3 py-2 text-sm text-slate-600 ring-1 ring-slate-100">“{h.note}”</blockquote>
              )}
            </div>
          </li>
        )
      })}
    </ol>
  )
}
