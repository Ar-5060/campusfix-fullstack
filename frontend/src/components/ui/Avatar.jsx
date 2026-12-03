import { initials } from '../../utils/format'

const COLORS = ['bg-brand-100 text-brand-800', 'bg-accent-500/15 text-accent-700', 'bg-amber-100 text-amber-800', 'bg-violet-100 text-violet-800', 'bg-rose-100 text-rose-800']

export default function Avatar({ name = '', size = 'md' }) {
  const color = COLORS[[...name].reduce((a, c) => a + c.charCodeAt(0), 0) % COLORS.length]
  const sizes = { sm: 'size-7 text-[11px]', md: 'size-9 text-xs', lg: 'size-11 text-sm' }
  return (
    <span className={`inline-flex shrink-0 items-center justify-center rounded-full font-semibold ${color} ${sizes[size]}`}>
      {initials(name)}
    </span>
  )
}
