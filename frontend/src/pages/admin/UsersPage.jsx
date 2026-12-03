import { Pencil, Search, UserPlus, UserX, Users } from 'lucide-react'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { departmentsApi, usersApi } from '../../api'
import Avatar from '../../components/ui/Avatar'
import { RoleBadge } from '../../components/ui/Badges'
import Button from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { EmptyState, ErrorAlert, Spinner } from '../../components/ui/Feedback'
import { Input, Select } from '../../components/ui/Field'
import Modal from '../../components/ui/Modal'
import { useCurrentUser } from '../../context/CurrentUserContext'
import { ROLE_META, ROLES } from '../../utils/constants'
import { formatDate } from '../../utils/format'

const EMPTY = { fullName: '', email: '', universityId: '', phone: '', role: 'STUDENT', departmentId: '', active: true }

function UserFormModal({ open, onClose, editing, departments, onSaved }) {
  const [values, setValues] = useState(EMPTY)
  const [errors, setErrors] = useState({})
  const [error, setError] = useState(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    if (!open) return
    setErrors({})
    setError(null)
    setValues(
      editing
        ? {
            fullName: editing.fullName, email: editing.email, universityId: editing.universityId,
            phone: editing.phone ?? '', role: editing.role, departmentId: editing.department?.id ?? '', active: editing.active,
          }
        : EMPTY,
    )
  }, [open, editing])

  const set = (field) => (e) => setValues((v) => ({ ...v, [field]: e.target.type === 'checkbox' ? e.target.checked : e.target.value }))

  async function submit(e) {
    e.preventDefault()
    const errs = {}
    if (values.fullName.trim().length < 2) errs.fullName = 'Full name must be at least 2 characters'
    if (!/^\S+@\S+\.\S+$/.test(values.email)) errs.email = 'Enter a valid email'
    if (values.universityId.trim().length < 3) errs.universityId = 'University ID must be at least 3 characters'
    setErrors(errs)
    if (Object.keys(errs).length) return

    const body = {
      ...values,
      phone: values.phone.trim() || null,
      departmentId: values.departmentId ? Number(values.departmentId) : null,
    }
    setSaving(true)
    setError(null)
    try {
      if (editing) await usersApi.update(editing.id, body)
      else await usersApi.create(body)
      onSaved()
    } catch (err) {
      setErrors(err.fieldErrors ?? {})
      setError(err)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={editing ? 'Edit user' : 'Add user'}
      description={editing ? `Update ${editing.fullName}'s profile and role.` : 'Create a student, staff or admin account.'}
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>Cancel</Button>
          <Button type="submit" form="user-form" loading={saving}>{editing ? 'Save changes' : 'Create user'}</Button>
        </>
      }
    >
      <form id="user-form" onSubmit={submit} className="space-y-4" noValidate>
        <ErrorAlert error={error} />
        <Input id="fullName" label="Full name" required value={values.fullName} onChange={set('fullName')} error={errors.fullName} placeholder="e.g. Sadia Islam" />
        <div className="grid gap-4 sm:grid-cols-2">
          <Input id="email" type="email" label="Email" required value={values.email} onChange={set('email')} error={errors.email} placeholder="name@diu.edu.bd" />
          <Input id="universityId" label="University ID" required value={values.universityId} onChange={set('universityId')} error={errors.universityId} placeholder="221-35-1234" />
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <Input id="phone" label="Phone" value={values.phone} onChange={set('phone')} error={errors.phone} placeholder="01XXXXXXXXX" />
          <Select id="role" label="Role" required value={values.role} onChange={set('role')} error={errors.role}>
            {ROLES.map((r) => <option key={r} value={r}>{ROLE_META[r].label}</option>)}
          </Select>
        </div>
        <Select id="departmentId" label="Department" value={values.departmentId} onChange={set('departmentId')} error={errors.departmentId}>
          <option value="">No department</option>
          {departments.map((d) => <option key={d.id} value={d.id}>{d.code} · {d.name}</option>)}
        </Select>
        {editing && (
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input type="checkbox" checked={values.active} onChange={set('active')} className="size-4 rounded border-slate-300 text-brand-700" />
            Account is active
          </label>
        )}
      </form>
    </Modal>
  )
}

export default function UsersPage() {
  const { user: me } = useCurrentUser()
  const [users, setUsers] = useState([])
  const [departments, setDepartments] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [role, setRole] = useState('')
  const [q, setQ] = useState('')
  const [modal, setModal] = useState({ open: false, editing: null })
  const [confirm, setConfirm] = useState(null)
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const [u, d] = await Promise.all([usersApi.list({ role }), departmentsApi.list()])
      setUsers(u)
      setDepartments(d)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }, [role])

  useEffect(() => { load() }, [load])

  const filtered = useMemo(() => {
    const term = q.trim().toLowerCase()
    if (!term) return users
    return users.filter((u) => [u.fullName, u.email, u.universityId].some((f) => f?.toLowerCase().includes(term)))
  }, [users, q])

  async function deactivate() {
    setBusy(true)
    try {
      await usersApi.deactivate(confirm.id)
      setConfirm(null)
      load()
    } catch (err) {
      setError(err)
      setConfirm(null)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="mb-1 text-xs font-semibold uppercase tracking-wider text-accent-600">Administration</p>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Users</h1>
          <p className="mt-1 text-sm text-slate-500">Students who report issues, staff who fix them, and admins who run the desk.</p>
        </div>
        <Button icon={UserPlus} onClick={() => setModal({ open: true, editing: null })}>Add user</Button>
      </div>

      <ErrorAlert error={error} />

      <Card>
        <div className="flex flex-col gap-3 border-b border-slate-100 p-4 sm:flex-row">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-slate-400" />
            <input
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Search by name, email or university ID"
              className="block w-full rounded-lg border-0 py-2 pl-9 pr-3 text-sm shadow-sm ring-1 ring-inset ring-slate-300 placeholder:text-slate-400 focus:ring-2 focus:ring-brand-600"
            />
          </div>
          <div className="sm:w-44">
            <Select id="role-filter" value={role} onChange={(e) => setRole(e.target.value)} aria-label="Filter by role">
              <option value="">All roles</option>
              {ROLES.map((r) => <option key={r} value={r}>{ROLE_META[r].label}</option>)}
            </Select>
          </div>
        </div>

        {loading ? (
          <Spinner />
        ) : filtered.length === 0 ? (
          <EmptyState icon={Users} title="No users found" message="Try a different search or role filter." />
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-100 text-sm">
              <thead className="bg-slate-50/80 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-3">Name</th>
                  <th className="px-5 py-3">University ID</th>
                  <th className="px-5 py-3">Role</th>
                  <th className="hidden px-5 py-3 md:table-cell">Department</th>
                  <th className="hidden px-5 py-3 lg:table-cell">Joined</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3 text-right"><span className="sr-only">Actions</span></th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filtered.map((u) => (
                  <tr key={u.id} className={`hover:bg-slate-50/60 ${u.active ? '' : 'opacity-60'}`}>
                    <td className="px-5 py-3">
                      <div className="flex items-center gap-3">
                        <Avatar name={u.fullName} />
                        <div className="min-w-0">
                          <p className="truncate font-medium text-slate-900">{u.fullName} {u.id === me.id && <span className="text-xs font-normal text-slate-400">(you)</span>}</p>
                          <p className="truncate text-xs text-slate-500">{u.email}</p>
                        </div>
                      </div>
                    </td>
                    <td className="whitespace-nowrap px-5 py-3 font-mono text-xs text-slate-600">{u.universityId}</td>
                    <td className="px-5 py-3"><RoleBadge role={u.role} /></td>
                    <td className="hidden px-5 py-3 text-slate-600 md:table-cell">{u.department ? u.department.code : '—'}</td>
                    <td className="hidden whitespace-nowrap px-5 py-3 text-slate-500 lg:table-cell">{formatDate(u.createdAt)}</td>
                    <td className="px-5 py-3">
                      <span className={`inline-flex items-center gap-1.5 text-xs font-medium ${u.active ? 'text-emerald-700' : 'text-slate-500'}`}>
                        <span className={`size-1.5 rounded-full ${u.active ? 'bg-emerald-500' : 'bg-slate-400'}`} />
                        {u.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td className="whitespace-nowrap px-5 py-3 text-right">
                      <button onClick={() => setModal({ open: true, editing: u })} className="rounded-md p-1.5 text-slate-400 hover:bg-slate-100 hover:text-brand-700" aria-label={`Edit ${u.fullName}`}>
                        <Pencil className="size-4" />
                      </button>
                      {u.active && u.id !== me.id && (
                        <button onClick={() => setConfirm(u)} className="rounded-md p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600" aria-label={`Deactivate ${u.fullName}`}>
                          <UserX className="size-4" />
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      <UserFormModal
        open={modal.open}
        editing={modal.editing}
        departments={departments}
        onClose={() => setModal({ open: false, editing: null })}
        onSaved={() => { setModal({ open: false, editing: null }); load() }}
      />

      <Modal
        open={!!confirm}
        onClose={() => setConfirm(null)}
        title="Deactivate user?"
        description={confirm ? `${confirm.fullName} will no longer be able to sign in. Their complaints and history stay.` : ''}
        footer={
          <>
            <Button variant="secondary" onClick={() => setConfirm(null)}>Cancel</Button>
            <Button variant="danger" loading={busy} onClick={deactivate}>Deactivate</Button>
          </>
        }
      >
        <p className="text-sm text-slate-600">You can turn the account back on later from Edit user.</p>
      </Modal>
    </div>
  )
}
