export default function Logo({ light = false }) {
  return (
    <div className="flex items-center gap-2.5">
      <svg viewBox="0 0 64 64" className="size-9 shrink-0" aria-hidden="true">
        <rect width="64" height="64" rx="14" fill={light ? '#ffffff' : '#0b2a5b'} fillOpacity={light ? 0.1 : 1} />
        <path d="M20 40l12-20 12 20" fill="none" stroke="#22c55e" strokeWidth="6" strokeLinecap="round" strokeLinejoin="round" />
        <circle cx="32" cy="44" r="4" fill="#fff" />
      </svg>
      <div className="leading-tight">
        <p className={`text-[15px] font-extrabold tracking-tight ${light ? 'text-white' : 'text-brand-900'}`}>
          Campus<span className="text-accent-500">Fix</span>
        </p>
        <p className={`text-[10px] font-medium uppercase tracking-[0.14em] ${light ? 'text-brand-200' : 'text-slate-500'}`}>
          Campus Service Desk
        </p>
      </div>
    </div>
  )
}
