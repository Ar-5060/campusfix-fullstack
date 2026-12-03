import { Building2, Pencil, Plus, Trash2 } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { departmentsApi } from '../../api'
import Button from '../../components/ui/Button'
import { Card, PageHeader } from '../../components/ui/Card'
import { EmptyState, ErrorAlert, Spinner } from '../../components/ui/Feedback'
import { Input } from '../../components/ui/Field'
import Modal from '../../components/ui/Modal'

function DepartmentModal({ open, editing, onClose, onSaved }) {
  const [values, setValues] = useState({ name: '', code: '' })
  const [errors, setErrors] = useState({})
  const [error, setError] = useState(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    if (!open) return
    setErrors({})
    setError(null)
    setValues(editing ? { name: editing.name, code: editing.code } : { name: '', code: '' })
  }, [open, editing])

  async function submit(e) {
    e.preventDefault()
    const errs = {}
    if (values.name.trim().length < 2) errs.name = 'Name must be at least 2 characters'
    if (!/^[A-Za-z]{2,10}$/.test(values.code)) errs.code = 'Code must be 2 to 10 letters, e.g. SWE'
    setErrors(errs)
    if (Object.keys(errs).length) return
    setSaving(true)
    setError(null)
    try {
      const body = { name: values.name.trim(), code: values.code.toUpperCase() }
      if (editing) await departmentsApi.update(editing.id, body)
      else await departmentsApi.create(body)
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
      title={editing ? 'Edit department' : 'Add department'}
      description="Departments tag where a complaint comes from, e.g. SWE or EEE."
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>Cancel</Button>
          <Button type="submit" form="dept-form" loading={saving}>{editing ? 'Save changes' : 'Add department'}</Button>
        </>
      }
    >
      <form id="dept-form" onSubmit={submit} className="space-y-4" noValidate>
        <ErrorAlert error={error} />
        <Input id="name" label="Name" required value={values.name} onChange={(e) => setValues({ ...values, name: e.target.value })} error={errors.name} placeholder="Software Engineering" />
        <Input id="code" label="Code" required value={values.code} onChange={(e) => setValues({ ...values, code: e.target.value.toUpperCase() })} error={errors.code} placeholder="SWE" hint="2 to 10 letters. Shown on badges and tables." />
      </form>
    </Modal>
  )
}

export default function DepartmentsPage() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [modal, setModal] = useState({ open: false, editing: null })
  const [confirm, setConfirm] = useState(null)
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const data = await departmentsApi.list()
      setItems(data)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  async function remove() {
    setBusy(true)
    try {
      await departmentsApi.remove(confirm.id)
      setConfirm(null)
      load()
    } catch (err) {
      // 409 RESOURCE_IN_USE: department still has users or complaints
      setError(err)
      setConfirm(null)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Administration"
        title="Departments"
        subtitle="Academic and office departments across the campus."
        actions={<Button icon={Plus} onClick={() => setModal({ open: true, editing: null })}>Add department</Button>}
      />
      <ErrorAlert error={error} />

      {loading ? (
        <Spinner />
      ) : items.length === 0 ? (
        <Card><EmptyState icon={Building2} title="No departments yet" message="Add your first department to start tagging complaints." /></Card>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
          {items.map((d) => (
            <Card key={d.id} className="group flex items-center gap-4 p-5">
              <div className="flex size-12 shrink-0 items-center justify-center rounded-xl bg-brand-900 font-mono text-sm font-bold tracking-wide text-white">
                {d.code}
              </div>
              <div className="min-w-0 flex-1">
                <p className="truncate font-semibold text-slate-900">{d.name}</p>
                <p className="text-xs text-slate-500">Code · {d.code}</p>
              </div>
              <div className="flex gap-1">
                <button onClick={() => setModal({ open: true, editing: d })} className="rounded-md p-1.5 text-slate-400 hover:bg-slate-100 hover:text-brand-700" aria-label={`Edit ${d.name}`}>
                  <Pencil className="size-4" />
                </button>
                <button onClick={() => setConfirm(d)} className="rounded-md p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600" aria-label={`Delete ${d.name}`}>
                  <Trash2 className="size-4" />
                </button>
              </div>
            </Card>
          ))}
        </div>
      )}

      <DepartmentModal
        open={modal.open}
        editing={modal.editing}
        onClose={() => setModal({ open: false, editing: null })}
        onSaved={() => { setModal({ open: false, editing: null }); load() }}
      />

      <Modal
        open={!!confirm}
        onClose={() => setConfirm(null)}
        title="Delete department?"
        description={confirm ? `${confirm.name} (${confirm.code}) will be removed.` : ''}
        footer={
          <>
            <Button variant="secondary" onClick={() => setConfirm(null)}>Cancel</Button>
            <Button variant="danger" loading={busy} onClick={remove}>Delete</Button>
          </>
        }
      >
        <p className="text-sm text-slate-600">A department that still has users or complaints cannot be deleted.</p>
      </Modal>
    </div>
  )
}
