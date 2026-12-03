export const STATUSES = ['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'REJECTED']
export const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'URGENT']
export const ROLES = ['STUDENT', 'STAFF', 'ADMIN']

export const STATUS_META = {
  OPEN:        { label: 'Open',        badge: 'bg-sky-50 text-sky-700 ring-sky-600/20',          dot: 'bg-sky-500',     bar: 'bg-sky-500' },
  ASSIGNED:    { label: 'Assigned',    badge: 'bg-indigo-50 text-indigo-700 ring-indigo-600/20', dot: 'bg-indigo-500',  bar: 'bg-indigo-500' },
  IN_PROGRESS: { label: 'In progress', badge: 'bg-amber-50 text-amber-800 ring-amber-600/20',    dot: 'bg-amber-500',   bar: 'bg-amber-500' },
  RESOLVED:    { label: 'Resolved',    badge: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20', dot: 'bg-emerald-500', bar: 'bg-emerald-500' },
  CLOSED:      { label: 'Closed',      badge: 'bg-slate-100 text-slate-700 ring-slate-500/20',   dot: 'bg-slate-400',   bar: 'bg-slate-400' },
  REJECTED:    { label: 'Rejected',    badge: 'bg-rose-50 text-rose-700 ring-rose-600/20',       dot: 'bg-rose-500',    bar: 'bg-rose-500' },
}

export const PRIORITY_META = {
  LOW:    { label: 'Low',    badge: 'bg-slate-50 text-slate-600 ring-slate-500/20' },
  MEDIUM: { label: 'Medium', badge: 'bg-blue-50 text-blue-700 ring-blue-600/20' },
  HIGH:   { label: 'High',   badge: 'bg-orange-50 text-orange-700 ring-orange-600/20' },
  URGENT: { label: 'Urgent', badge: 'bg-rose-600 text-white ring-rose-700' },
}

export const ROLE_META = {
  STUDENT: { label: 'Student', badge: 'bg-brand-50 text-brand-700 ring-brand-600/20' },
  STAFF:   { label: 'Staff',   badge: 'bg-amber-50 text-amber-800 ring-amber-600/20' },
  ADMIN:   { label: 'Admin',   badge: 'bg-accent-500/10 text-accent-700 ring-accent-600/20' },
}

/** How each backend action appears as a button. */
export const ACTION_META = {
  START:    { label: 'Start work',        variant: 'primary', to: 'IN_PROGRESS' },
  RESOLVE:  { label: 'Mark resolved',     variant: 'success', to: 'RESOLVED', note: 'Resolution note', required: true },
  CLOSE:    { label: 'Confirm & close',   variant: 'success', to: 'CLOSED' },
  REOPEN:   { label: 'Not fixed, reopen', variant: 'secondary', to: 'IN_PROGRESS', note: 'What is still wrong?', required: true },
  REJECT:   { label: 'Reject',            variant: 'danger', to: 'REJECTED', note: 'Reason for rejecting', required: true },
  CANCEL:   { label: 'Cancel complaint',  variant: 'danger', to: 'REJECTED', note: 'Why are you cancelling?', required: true },
}
