import { Send } from 'lucide-react'
import { useEffect, useState } from 'react'
import { categoriesApi, departmentsApi } from '../../api'
import { PRIORITIES, PRIORITY_META } from '../../utils/constants'
import Button from '../ui/Button'
import { ErrorAlert } from '../ui/Feedback'
import { Input, Select, TextArea } from '../ui/Field'

const EMPTY = { title: '', description: '', location: '', priority: 'MEDIUM', categoryId: '', departmentId: '' }

const PRIORITY_HELP = {
  LOW: 'Minor inconvenience, e.g. a broken chair in a corridor',
  MEDIUM: "Affects one person's work, e.g. one lab PC not booting",
  HIGH: 'Affects a whole class or room, e.g. projector not working',
  URGENT: 'Safety risk, e.g. exposed wire or water near a socket',
}

/** Simple client-side checks; the backend validates again and its messages win. */
function validate(v) {
  const e = {}
  if (v.title.trim().length < 5) e.title = 'Title must be at least 5 characters'
  if (v.description.trim().length < 10) e.description = 'Please describe the problem (at least 10 characters)'
  if (v.location.trim().length < 2) e.location = 'Where is the problem?'
  if (!v.categoryId) e.categoryId = 'Choose a category'
  if (!v.departmentId) e.departmentId = 'Choose a department'
  return e
}

export default function ComplaintForm({ initialValues, defaultDepartmentId, onSubmit, submitLabel = 'Submit complaint' }) {
  const [values, setValues] = useState(() => ({
    ...EMPTY,
    departmentId: defaultDepartmentId ?? '',
    ...(initialValues ?? {}),
  }))
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState(null)
  const [saving, setSaving] = useState(false)
  const [categories, setCategories] = useState([])
  const [departments, setDepartments] = useState([])

  useEffect(() => {
    categoriesApi.list({ active: true }).then(setCategories).catch(setServerError)
    departmentsApi.list().then(setDepartments).catch(setServerError)
  }, [])

  const set = (field) => (e) => setValues((v) => ({ ...v, [field]: e.target.value }))

  const submit = async (e) => {
    e.preventDefault()
    const clientErrors = validate(values)
    setErrors(clientErrors)
    if (Object.keys(clientErrors).length) return
    setSaving(true)
    setServerError(null)
    try {
      await onSubmit({ ...values, categoryId: Number(values.categoryId), departmentId: Number(values.departmentId) })
    } catch (err) {
      setServerError(err)
      setErrors(Object.fromEntries((err.fieldErrors ?? []).map((f) => [f.field, f.message])))
      setSaving(false)
    }
  }

  return (
    <form onSubmit={submit} noValidate className="space-y-5">
      <ErrorAlert error={serverError} />
      <Input id="title" label="Title" required placeholder="e.g. AC not working in Room 304" value={values.title} onChange={set('title')} error={errors.title} maxLength={120} />
      <TextArea
        id="description" label="Description" required value={values.description} onChange={set('description')} error={errors.description} maxLength={2000}
        placeholder="What is wrong, since when, and how it affects classes. The more detail, the faster it gets fixed."
        hint={`${values.description.length}/2000`}
      />
      <div className="grid gap-5 sm:grid-cols-2">
        <Input id="location" label="Location" required placeholder="e.g. Room 304, AB-4" value={values.location} onChange={set('location')} error={errors.location} maxLength={120} />
        <Select id="categoryId" label="Category" required value={values.categoryId} onChange={set('categoryId')} error={errors.categoryId}>
          <option value="">Select a category</option>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </Select>
        <Select id="departmentId" label="Department" required value={values.departmentId} onChange={set('departmentId')} error={errors.departmentId}>
          <option value="">Select a department</option>
          {departments.map((d) => <option key={d.id} value={d.id}>{d.name} ({d.code})</option>)}
        </Select>
        <Select id="priority" label="Priority" required value={values.priority} onChange={set('priority')} hint={PRIORITY_HELP[values.priority]}>
          {PRIORITIES.map((p) => <option key={p} value={p}>{PRIORITY_META[p].label}</option>)}
        </Select>
      </div>
      <div className="flex justify-end gap-2 border-t border-slate-100 pt-5">
        <Button type="submit" icon={Send} loading={saving}>{submitLabel}</Button>
      </div>
    </form>
  )
}
