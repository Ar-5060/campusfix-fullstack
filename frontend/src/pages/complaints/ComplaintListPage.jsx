import { PlusCircle, Search, SearchX, X } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { categoriesApi, complaintsApi, departmentsApi } from '../../api'
import ComplaintTable from '../../components/complaints/ComplaintTable'
import Button from '../../components/ui/Button'
import { Card, PageHeader } from '../../components/ui/Card'
import { EmptyState, ErrorAlert, Spinner } from '../../components/ui/Feedback'
import Pagination from '../../components/ui/Pagination'
import { useCurrentUser } from '../../context/CurrentUserContext'
import { PRIORITIES, PRIORITY_META, STATUSES, STATUS_META } from '../../utils/constants'

const TITLES = {
  STUDENT: ['My complaints', 'Everything you have reported, newest first.'],
  STAFF: ['Assigned to me', 'Jobs the facilities office has assigned to you.'],
  ADMIN: ['All complaints', 'Every service request across campus.'],
}

const selectCls = 'rounded-lg border-0 bg-white py-2 pl-3 pr-8 text-sm text-slate-700 shadow-sm ring-1 ring-inset ring-slate-300 focus:ring-2 focus:ring-brand-600'

export default function ComplaintListPage() {
  const { user } = useCurrentUser()
  const [params, setParams] = useSearchParams()
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [categories, setCategories] = useState([])
  const [departments, setDepartments] = useState([])
  const [search, setSearch] = useState(params.get('q') ?? '')

  // Filters live in the URL, so refresh / back button / shared links keep them.
  const statuses = params.getAll('status')
  const filters = {
    status: statuses,
    priority: params.get('priority') ?? '',
    categoryId: params.get('categoryId') ?? '',
    departmentId: params.get('departmentId') ?? '',
    q: params.get('q') ?? '',
    page: Number(params.get('page') ?? 0),
    size: 10,
    sort: params.get('sort') ?? 'createdAt,desc',
  }
  const key = params.toString()

  useEffect(() => {
    categoriesApi.list().then(setCategories).catch(() => {})
    departmentsApi.list().then(setDepartments).catch(() => {})
  }, [])

  useEffect(() => {
    let ignore = false
    setError(null)
    complaintsApi.list(filters)
      .then((d) => !ignore && setData(d))
      .catch((e) => !ignore && setError(e))
    return () => { ignore = true }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key])

  const update = (changes) => {
    const next = new URLSearchParams(params)
    Object.entries(changes).forEach(([k, v]) => {
      next.delete(k)
      ;(Array.isArray(v) ? v : [v]).filter((x) => x !== '' && x != null).forEach((x) => next.append(k, x))
    })
    if (!('page' in changes)) next.delete('page')
    setParams(next)
  }

  const hasFilters = statuses.length || filters.priority || filters.categoryId || filters.departmentId || filters.q
  const [title, subtitle] = TITLES[user.role]

  return (
    <div className="animate-fade-in">
      <PageHeader
        eyebrow="Complaints"
        title={title}
        subtitle={subtitle}
        actions={user.role === 'STUDENT' && <Link to="/complaints/new"><Button icon={PlusCircle}>New complaint</Button></Link>}
      />

      <Card>
        {/* Status tabs */}
        <div className="flex gap-1 overflow-x-auto border-b border-slate-100 px-3 pt-3">
          {[['', 'All'], ...STATUSES.map((s) => [s, STATUS_META[s].label])].map(([value, label]) => {
            const active = value === '' ? statuses.length === 0 : statuses.length === 1 && statuses[0] === value
            return (
              <button
                key={label} onClick={() => update({ status: value ? [value] : [] })}
                className={`whitespace-nowrap rounded-t-lg border-b-2 px-3 py-2 text-sm font-medium transition ${
                  active ? 'border-brand-700 text-brand-800' : 'border-transparent text-slate-500 hover:text-slate-800'}`}
              >{label}</button>
            )
          })}
        </div>

        {/* Filters */}
        <div className="flex flex-col gap-3 border-b border-slate-100 p-4 lg:flex-row lg:items-center">
          <form className="relative flex-1" onSubmit={(e) => { e.preventDefault(); update({ q: search.trim() }) }}>
            <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-slate-400" />
            <input
              value={search} onChange={(e) => setSearch(e.target.value)}
              placeholder="Search title, description or ticket no (press Enter)"
              className="w-full rounded-lg border-0 bg-white py-2 pl-9 pr-3 text-sm shadow-sm ring-1 ring-inset ring-slate-300 placeholder:text-slate-400 focus:ring-2 focus:ring-brand-600"
            />
          </form>
          <div className="grid grid-cols-2 gap-2 sm:flex">
            <select className={selectCls} value={filters.priority} onChange={(e) => update({ priority: e.target.value })}>
              <option value="">Any priority</option>
              {PRIORITIES.map((p) => <option key={p} value={p}>{PRIORITY_META[p].label}</option>)}
            </select>
            <select className={selectCls} value={filters.categoryId} onChange={(e) => update({ categoryId: e.target.value })}>
              <option value="">Any category</option>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            <select className={selectCls} value={filters.departmentId} onChange={(e) => update({ departmentId: e.target.value })}>
              <option value="">Any department</option>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.code}</option>)}
            </select>
            <select className={selectCls} value={filters.sort} onChange={(e) => update({ sort: e.target.value })}>
              <option value="createdAt,desc">Newest first</option>
              <option value="createdAt,asc">Oldest first</option>
              <option value="updatedAt,desc">Recently updated</option>
              <option value="priority,desc">Priority</option>
            </select>
          </div>
          {hasFilters ? (
            <Button variant="ghost" icon={X} onClick={() => { setSearch(''); setParams({}) }}>Clear</Button>
          ) : null}
        </div>

        <ErrorAlert error={error} className="m-4" />
        {!data && !error && <Spinner />}
        {data && data.content.length === 0 && (
          <EmptyState
            icon={hasFilters ? SearchX : undefined}
            title={hasFilters ? 'No complaints match these filters' : 'No complaints yet'}
            message={hasFilters ? 'Try removing a filter or searching for something else.'
              : user.role === 'STUDENT' ? 'Spotted something broken on campus? Report it and track it here.' : 'Nothing to work on right now.'}
            action={user.role === 'STUDENT' && !hasFilters && <Link to="/complaints/new"><Button icon={PlusCircle}>Report a problem</Button></Link>}
          />
        )}
        {data && data.content.length > 0 && (
          <>
            <ComplaintTable items={data.content} showReporter={user.role !== 'STUDENT'} showAssignee={user.role !== 'STAFF'} />
            <Pagination {...data} onPageChange={(p) => update({ page: String(p) })} />
          </>
        )}
      </Card>
    </div>
  )
}
