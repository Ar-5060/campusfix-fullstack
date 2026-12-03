import { ChevronRight, MapPin } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { timeAgo } from '../../utils/format'
import { PriorityBadge, StatusBadge } from '../ui/Badges'

/** Table on desktop, stacked cards on mobile. */
export default function ComplaintTable({ items, showReporter = true, showAssignee = true }) {
  const navigate = useNavigate()
  const open = (id) => navigate(`/complaints/${id}`)

  return (
    <>
      <div className="hidden overflow-x-auto md:block">
        <table className="min-w-full text-sm">
          <thead>
            <tr className="border-b border-slate-100 text-left text-xs font-semibold uppercase tracking-wider text-slate-500">
              <th className="px-5 py-3">Complaint</th>
              <th className="px-3 py-3">Status</th>
              <th className="px-3 py-3">Priority</th>
              <th className="px-3 py-3">Category</th>
              {showReporter && <th className="px-3 py-3">Reported by</th>}
              {showAssignee && <th className="px-3 py-3">Assignee</th>}
              <th className="px-3 py-3">Updated</th>
              <th className="w-8" />
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {items.map((c) => (
              <tr key={c.id} onClick={() => open(c.id)} className="group cursor-pointer transition hover:bg-brand-50/40">
                <td className="max-w-sm px-5 py-3.5">
                  <p className="font-mono text-[11px] font-medium text-slate-400">{c.ticketNo}</p>
                  <p className="truncate font-medium text-slate-900 group-hover:text-brand-700">{c.title}</p>
                  <p className="mt-0.5 flex items-center gap-1 truncate text-xs text-slate-500">
                    <MapPin className="size-3" /> {c.location} · {c.departmentCode}
                  </p>
                </td>
                <td className="px-3 py-3.5"><StatusBadge status={c.status} /></td>
                <td className="px-3 py-3.5"><PriorityBadge priority={c.priority} /></td>
                <td className="px-3 py-3.5 text-slate-600">{c.categoryName}</td>
                {showReporter && <td className="px-3 py-3.5 text-slate-600">{c.createdByName}</td>}
                {showAssignee && <td className="px-3 py-3.5 text-slate-600">{c.assignedToName ?? <span className="text-slate-400">Unassigned</span>}</td>}
                <td className="whitespace-nowrap px-3 py-3.5 text-slate-500">{timeAgo(c.updatedAt)}</td>
                <td className="pr-4"><ChevronRight className="size-4 text-slate-300 group-hover:text-brand-600" /></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <ul className="divide-y divide-slate-100 md:hidden">
        {items.map((c) => (
          <li key={c.id} onClick={() => open(c.id)} className="cursor-pointer px-4 py-3.5 active:bg-slate-50">
            <div className="flex items-center justify-between gap-2">
              <span className="font-mono text-[11px] text-slate-400">{c.ticketNo}</span>
              <StatusBadge status={c.status} />
            </div>
            <p className="mt-1 font-medium text-slate-900">{c.title}</p>
            <div className="mt-2 flex flex-wrap items-center gap-2 text-xs text-slate-500">
              <PriorityBadge priority={c.priority} /> {c.categoryName} · {timeAgo(c.updatedAt)}
            </div>
          </li>
        ))}
      </ul>
    </>
  )
}
