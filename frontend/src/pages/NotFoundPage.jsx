import { MapPinOff } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-slate-50 px-6 text-center">
      <div className="mb-5 rounded-full bg-brand-50 p-4"><MapPinOff className="size-8 text-brand-700" /></div>
      <p className="text-sm font-semibold uppercase tracking-wider text-accent-600">404</p>
      <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-900">This room isn't on the campus map</h1>
      <p className="mt-2 max-w-md text-sm text-slate-500">The page you're looking for doesn't exist or was moved.</p>
      <Link to="/" className="mt-6 rounded-lg bg-brand-800 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700">Back to dashboard</Link>
    </div>
  )
}
