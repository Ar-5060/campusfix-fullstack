import { Pencil, UserPlus } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { complaintsApi, usersApi } from '../../api'
import { ACTION_META } from '../../utils/constants'
import Button from '../ui/Button'
import { ErrorAlert } from '../ui/Feedback'
import { Select, TextArea } from '../ui/Field'
import Modal from '../ui/Modal'

/**
 * Renders ONLY the buttons the backend allows (complaint.allowedActions),
 * so workflow rules are never duplicated in the frontend.
 */
export default function ComplaintActions({ complaint, onChanged }) {
  const navigate = useNavigate()
  const [dialog, setDialog] = useState(null) // { type: 'status', action } | { type: 'assign', reassign }
  const [note, setNote] = useState('')
  const [staffId, setStaffId] = useState('')
  const [staff, setStaff] = useState([])
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(null)
  const actions = complaint.allowedActions ?? []

  useEffect(() => {
    if (dialog?.type === 'assign') usersApi.list({ role: 'STAFF', active: true }).then(setStaff).catch(setError)
  }, [dialog])

  const openDialog = (d) => { setDialog(d); setNote(''); setStaffId(''); setError(null) }
  const close = () => !saving && setDialog(null)

  const run = async (fn) => {
    setSaving(true)
    setError(null)
    try {
      const updated = await fn()
      setDialog(null)
      onChanged(updated)
    } catch (e) {
      setError(e)
    } finally {
      setSaving(false)
    }
  }

  const changeStatus = (action, withNote) =>
    run(() => complaintsApi.changeStatus(complaint.id, { status: ACTION_META[action].to, note: withNote || null }))

  if (!actions.length) {
    return <p className="text-sm text-slate-500">No actions available for you on this complaint.</p>
  }

  const meta = dialog?.type === 'status' ? ACTION_META[dialog.action] : null

  return (
    <>
      <div className="flex flex-wrap gap-2">
        {actions.includes('EDIT') && <Button variant="secondary" icon={Pencil} onClick={() => navigate(`/complaints/${complaint.id}/edit`)}>Edit</Button>}
        {actions.includes('ASSIGN') && <Button icon={UserPlus} onClick={() => openDialog({ type: 'assign' })}>Assign staff</Button>}
        {actions.includes('REASSIGN') && <Button variant="secondary" icon={UserPlus} onClick={() => openDialog({ type: 'assign', reassign: true })}>Reassign</Button>}
        {['START', 'RESOLVE', 'CLOSE', 'REOPEN', 'REJECT', 'CANCEL'].filter((a) => actions.includes(a)).map((a) => (
          <Button
            key={a} variant={ACTION_META[a].variant} loading={saving && !dialog}
            onClick={() => (ACTION_META[a].note ? openDialog({ type: 'status', action: a }) : changeStatus(a))}
          >{ACTION_META[a].label}</Button>
        ))}
      </div>
      {!dialog && <ErrorAlert error={error} className="mt-3" />}

      <Modal
        open={dialog?.type === 'status'} onClose={close}
        title={meta?.label} description={`${complaint.ticketNo} · ${complaint.title}`}
        footer={<>
          <Button variant="secondary" onClick={close}>Back</Button>
          <Button variant={meta?.variant === 'danger' ? 'primary' : meta?.variant} loading={saving}
            disabled={meta?.required && !note.trim()} onClick={() => changeStatus(dialog.action, note.trim())}>
            {meta?.label}
          </Button>
        </>}
      >
        <ErrorAlert error={error} />
        <TextArea id="note" label={meta?.note} required={meta?.required} value={note} onChange={(e) => setNote(e.target.value)} maxLength={1000} rows={4}
          placeholder={dialog?.action === 'RESOLVE' ? 'e.g. Replaced the AC capacitor, cooling is back to normal.' : ''} />
      </Modal>

      <Modal
        open={dialog?.type === 'assign'} onClose={close}
        title={dialog?.reassign ? 'Reassign complaint' : 'Assign to staff'}
        description={`${complaint.ticketNo} · ${complaint.title}`}
        footer={<>
          <Button variant="secondary" onClick={close}>Back</Button>
          <Button loading={saving} disabled={!staffId}
            onClick={() => run(() => complaintsApi.assign(complaint.id, { staffId: Number(staffId), note: note.trim() || null }))}>
            {dialog?.reassign ? 'Reassign' : 'Assign'}
          </Button>
        </>}
      >
        <ErrorAlert error={error} />
        <Select id="staff" label="Staff member" required value={staffId} onChange={(e) => setStaffId(e.target.value)}>
          <option value="">Select a technician</option>
          {staff.filter((s) => s.id !== complaint.assignedTo?.id).map((s) => (
            <option key={s.id} value={s.id}>{s.fullName} · {s.universityId}</option>
          ))}
        </Select>
        <TextArea id="assign-note" label="Note for the technician" value={note} onChange={(e) => setNote(e.target.value)} rows={3} maxLength={1000}
          placeholder="Optional, e.g. Please check the power line first." />
      </Modal>
    </>
  )
}
