import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { complaintsApi } from '../../api'
import ComplaintForm from '../../components/complaints/ComplaintForm'
import { Card, PageHeader } from '../../components/ui/Card'
import { ErrorAlert, Spinner } from '../../components/ui/Feedback'

export default function ComplaintEditPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [complaint, setComplaint] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    complaintsApi.get(id).then(setComplaint).catch(setError)
  }, [id])

  const submit = async (body) => {
    await complaintsApi.update(id, body)
    navigate(`/complaints/${id}`)
  }

  return (
    <div className="animate-fade-in">
      <PageHeader eyebrow={complaint?.ticketNo ?? 'Edit'} title="Edit complaint" subtitle="You can edit a complaint until the facilities office assigns it." />
      <ErrorAlert error={error} />
      {!complaint && !error && <Spinner />}
      {complaint && (
        <Card className="max-w-3xl p-6">
          <ComplaintForm
            submitLabel="Save changes"
            onSubmit={submit}
            initialValues={{
              title: complaint.title,
              description: complaint.description,
              location: complaint.location,
              priority: complaint.priority,
              categoryId: String(complaint.category.id),
              departmentId: String(complaint.department.id),
            }}
          />
        </Card>
      )}
    </div>
  )
}
