import { AlertTriangle, Inbox, Loader2 } from 'lucide-react'

export function Spinner({ label = 'Loading…' }) {
  return (
    <div className="flex items-center justify-center gap-3 py-16 text-sm text-slate-500">
      <Loader2 className="size-5 animate-spin text-brand-600" /> {label}
    </div>
  )
}

export function ErrorAlert({ error, className = '' }) {
  if (!error) return null
  return (
    <div className={`flex items-start gap-3 rounded-lg bg-rose-50 p-3.5 text-sm text-rose-800 ring-1 ring-rose-200 ${className}`}>
      <AlertTriangle className="mt-0.5 size-4 shrink-0" />
      <div>
        <p className="font-medium">{error.message}</p>
        {error.code === 'NETWORK_ERROR' && (
          <p className="mt-1 text-rose-700">Start the backend with <code className="font-mono">mvnw spring-boot:run</code>, then refresh.</p>
        )}
      </div>
    </div>
  )
}

export function EmptyState({ icon: Icon = Inbox, title, message, action }) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-16 text-center">
      <div className="mb-4 rounded-full bg-brand-50 p-3"><Icon className="size-6 text-brand-600" /></div>
      <h3 className="text-sm font-semibold text-slate-900">{title}</h3>
      {message && <p className="mt-1 max-w-sm text-sm text-slate-500">{message}</p>}
      {action && <div className="mt-5">{action}</div>}
    </div>
  )
}
