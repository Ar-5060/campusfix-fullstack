import { Lightbulb } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { complaintsApi } from '../../api'
import ComplaintForm from '../../components/complaints/ComplaintForm'
import { Card, PageHeader } from '../../components/ui/Card'
import { useCurrentUser } from '../../context/CurrentUserContext'

const TIPS = [
  'Write the exact room and building, e.g. "Room 304, AB-4".',
  'One problem per complaint makes it faster to assign.',
  'Use Urgent only for safety risks like exposed wires or water leaks near sockets.',
]

export default function ComplaintCreatePage() {
  const { user } = useCurrentUser()
  const navigate = useNavigate()

  const submit = async (body) => {
    const created = await complaintsApi.create(body)
    navigate(`/complaints/${created.id}`, { state: { justCreated: true } })
  }

  return (
    <div className="animate-fade-in">
      <PageHeader eyebrow="New complaint" title="Report a problem" subtitle="The facilities office will review it and assign the right technician." />
      <div className="grid gap-6 lg:grid-cols-3">
        <Card className="p-6 lg:col-span-2">
          <ComplaintForm onSubmit={submit} defaultDepartmentId={user.department?.id} />
        </Card>
        <Card className="h-fit p-5">
          <h3 className="flex items-center gap-2 text-sm font-semibold text-slate-900">
            <Lightbulb className="size-4 text-amber-500" /> Tips for a quick fix
          </h3>
          <ul className="mt-3 space-y-2.5 text-sm text-slate-600">
            {TIPS.map((t) => <li key={t} className="flex gap-2"><span className="mt-2 size-1 shrink-0 rounded-full bg-slate-400" />{t}</li>)}
          </ul>
        </Card>
      </div>
    </div>
  )
}
