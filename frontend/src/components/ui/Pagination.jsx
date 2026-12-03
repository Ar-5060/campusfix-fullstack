import { ChevronLeft, ChevronRight } from 'lucide-react'

export default function Pagination({ page, totalPages, totalElements, size, onPageChange }) {
  if (!totalElements) return null
  const from = page * size + 1
  const to = Math.min((page + 1) * size, totalElements)
  return (
    <div className="flex items-center justify-between border-t border-slate-100 px-5 py-3 text-sm">
      <p className="text-slate-500">
        Showing <span className="font-medium text-slate-700">{from}–{to}</span> of{' '}
        <span className="font-medium text-slate-700">{totalElements}</span>
      </p>
      <div className="flex items-center gap-1">
        <button
          className="rounded-md p-1.5 text-slate-500 hover:bg-slate-100 disabled:opacity-40"
          disabled={page === 0} onClick={() => onPageChange(page - 1)} aria-label="Previous page"
        ><ChevronLeft className="size-4" /></button>
        <span className="px-2 text-slate-600">Page {page + 1} of {Math.max(totalPages, 1)}</span>
        <button
          className="rounded-md p-1.5 text-slate-500 hover:bg-slate-100 disabled:opacity-40"
          disabled={page + 1 >= totalPages} onClick={() => onPageChange(page + 1)} aria-label="Next page"
        ><ChevronRight className="size-4" /></button>
      </div>
    </div>
  )
}
