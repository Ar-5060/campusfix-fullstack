import { PRIORITY_META, ROLE_META, STATUS_META } from '../../utils/constants'

const pill = 'inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset whitespace-nowrap'

export function StatusBadge({ status }) {
  const m = STATUS_META[status] ?? STATUS_META.OPEN
  return (
    <span className={`${pill} ${m.badge}`}>
      <span className={`size-1.5 rounded-full ${m.dot}`} />
      {m.label}
    </span>
  )
}

export function PriorityBadge({ priority }) {
  const m = PRIORITY_META[priority] ?? PRIORITY_META.MEDIUM
  return <span className={`${pill} ${m.badge}`}>{m.label}</span>
}

export function RoleBadge({ role }) {
  const m = ROLE_META[role] ?? ROLE_META.STUDENT
  return <span className={`${pill} ${m.badge}`}>{m.label}</span>
}
