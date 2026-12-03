import { Pencil, Plus, Power, Tags } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { categoriesApi } from '../../api'
import Button from '../../components/ui/Button'
import { Card, PageHeader } from '../../components/ui/Card'
import { EmptyState, ErrorAlert, Spinner } from '../../components/ui/Feedback'
import { Input, TextArea } from '../../components/ui/Field'
import Modal from '../../components/ui/Modal'

const EMPTY = { name: '', description: '', active: true }

function CategoryModal({ open, editing, onClose, onSaved }) {
  const [values, setValues] = useState(EMPTY)
  const [errors, setErrors] = useState({})
  const [error, setError] = useState(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    if (!open) return
    setErrors({})
    setError(null)
    setValues(editing ? { name: editing.name, description: editing.description ?? '', active: editing.active } : EMPTY)
  }, [open, editing])

  async function submit(e) {
    e.preventDefault()
    const errs = {}
    if (values.name.trim().length < 2) errs.name = 'Name must be at least 2 characters'
    if (values.description.length > 255) errs.description = 'Description must be at most 255 characters'
    setErrors(errs)
    if (Object.keys(errs).length) return
    setSaving(true)
    setError(null)
    try {
      const body = { name: values.name.trim(), description: values.description.trim() || null, active: values.active }
      if (editing) await categoriesApi.update(editing.id, body)
      else await categoriesApi.create(body)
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
      title={editing ? 'Edit category' : 'Add category'}
      description="Categories help route a complaint to the right team."
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>Cancel</Button>
          <Button type="submit" form="cat-form" loading={saving}>{editing ? 'Save changes' : 'Add category'}</Button>
        </>
      }
    >
      <form id="cat-form" onSubmit={submit} className="space-y-4" noValidate>
        <ErrorAlert error={error} />
        <Input id="name" label="Name" required value={values.name} onChange={(e) => setValues({ ...values, name: e.target.value })} error={errors.name} placeholder="Lab Equipment" />
        <TextArea id="description" rows={3} label="Description" value={values.description} onChange={(e) => setValues({ ...values, description: e.target.value })} error={errors.description} hint={`${values.description.length}/255`} placeholder="PCs, projectors and other lab devices" />
        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input type="checkbox" checked={values.active} onChange={(e) => setValues({ ...values, active: e.target.checked })} className="size-4 rounded border-slate-300" />
          Students can pick this category
        </label>
      </form>
    </Modal>
  )
}

export default function CategoriesPage() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [modal, setModal] = useState({ open: false, editing: null })
  const [busyId, setBusyId] = useState(null)

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const data = await categoriesApi.list()
      setItems(data)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  async function toggle(c) {
    setBusyId(c.id)
    setError(null)
    try {
      if (c.active) await categoriesApi.deactivate(c.id)
      else await categoriesApi.update(c.id, { name: c.name, description: c.description ?? null, active: true })
      await load()
    } catch (err) {
      setError(err)
    } finally {
      setBusyId(null)
    }
  }

  const activeCount = items.filter((c) => c.active).length

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Administration"
        title="Categories"
        subtitle={`${activeCount} active of ${items.length}. Inactive categories stay on old complaints but can't be picked for new ones.`}
        actions={<Button icon={Plus} onClick={() => setModal({ open: true, editing: null })}>Add category</Button>}
      />
      <ErrorAlert error={error} />

      <Card>
        {loading ? (
          <Spinner />
        ) : items.length === 0 ? (
          <EmptyState icon={Tags} title="No categories yet" message="Add categories like Electrical, Wi-Fi or Classroom." />
        ) : (
          <ul className="divide-y divide-slate-100">
            {items.map((c) => (
              <li key={c.id} className={`flex items-center gap-4 px-5 py-4 ${c.active ? '' : 'bg-slate-50/60'}`}>
                <div className={`flex size-10 shrink-0 items-center justify-center rounded-lg ${c.active ? 'bg-accent-500/10 text-accent-700' : 'bg-slate-100 text-slate-400'}`}>
                  <Tags className="size-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <p className={`font-medium ${c.active ? 'text-slate-900' : 'text-slate-500'}`}>{c.name}</p>
                    {!c.active && <span className="rounded-full bg-slate-200 px-2 py-0.5 text-[11px] font-semibold text-slate-600">Inactive</span>}
                  </div>
                  {c.description && <p className="mt-0.5 truncate text-sm text-slate-500">{c.description}</p>}
                </div>
                <div className="flex shrink-0 gap-1">
                  <Button variant="ghost" icon={Pencil} onClick={() => setModal({ open: true, editing: c })} aria-label={`Edit ${c.name}`}>
                    <span className="hidden sm:inline">Edit</span>
                  </Button>
                  <Button variant={c.active ? 'danger' : 'secondary'} icon={Power} loading={busyId === c.id} onClick={() => toggle(c)}>
                    <span className="hidden sm:inline">{c.active ? 'Deactivate' : 'Activate'}</span>
                  </Button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Card>

      <CategoryModal
        open={modal.open}
        editing={modal.editing}
        onClose={() => setModal({ open: false, editing: null })}
        onSaved={() => { setModal({ open: false, editing: null }); load() }}
      />
    </div>
  )
}
