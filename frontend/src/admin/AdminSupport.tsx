import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { Badge, Button, Dialog, Empty, FormMessage, Pager, PageTitle, Select, Textarea, useSubmit, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { dayAndTime } from '../lib/format'
import { SUPPORT_STATUS } from '../lib/support'
import type { Page, Support } from '../lib/types'

export function AdminSupportPage() {
  const [page, setPage] = useState(0)
  const [open, setOpen] = useState<Support | null>(null)
  const query = useQuery({ queryKey: ['admin', 'support', page], queryFn: () => api<Page<Support>>(`/admin/support?page=${page}`) })
  return (
    <>
      <PageTitle>Complaints and returns</PageTitle>
      {!query.data ? <Waiting query={query} /> : query.data.total === 0 ? <Empty title="No complaints or returns" /> : (
        <ul className="space-y-3">
          {query.data.items.map((r) => (
            <li key={r.id} className="flex flex-wrap items-start justify-between gap-3 rounded-xl border border-stone-200 bg-white p-4">
              <div className="min-w-0">
                <p className="flex flex-wrap items-center gap-2"><strong>{r.type === 'RETURN' ? 'Return' : 'Complaint'}: {r.productName}</strong><Badge tone={SUPPORT_STATUS[r.status].tone}>{SUPPORT_STATUS[r.status].label}</Badge></p>
                <p className="text-sm text-stone-600"><Link to={`/admin/orders/${r.orderId}`} className="text-brand-700 underline">{r.orderNumber}</Link>, {r.customerName}, <a href={`tel:${r.phone}`} className="text-brand-700 underline">{r.phone}</a>, {dayAndTime(r.createdAt)}</p>
                <p className="mt-2 max-w-prose break-words"><strong>{r.reason}.</strong> {r.description}</p>
                {r.answer && <p className="mt-2 max-w-prose break-words text-stone-600">Your answer: {r.answer}</p>}
              </div>
              <Button small look="outline" onClick={() => setOpen(r)}>Answer</Button>
            </li>
          ))}
        </ul>
      )}
      <Pager page={page} pages={query.data?.pages ?? 0} onChange={setPage} />
      <Dialog open={!!open} onClose={() => setOpen(null)} title="Answer the customer">{open && <AnswerForm request={open} onDone={() => setOpen(null)} />}</Dialog>
    </>
  )
}

function AnswerForm({ request, onDone }: { request: Support; onDone: () => void }) {
  const client = useQueryClient()
  const form = useSubmit()
  return (
    <form className="space-y-4" onSubmit={form.onSubmit(async (v) => {
      await api(`/admin/support/${request.id}`, 'PUT', v)
      await client.invalidateQueries({ queryKey: ['admin'] })
      onDone()
    })}>
      <FormMessage>{form.message}</FormMessage>
      <Select label="Status" name="status" defaultValue={request.status} options={Object.entries(SUPPORT_STATUS).map(([value, s]) => ({ value, label: s.label }))} />
      <Textarea label="Answer (the customer sees it)" name="answer" maxLength={1000} defaultValue={request.answer ?? ''} error={form.fields.answer} />
      {request.type === 'RETURN' && <p className="text-sm text-stone-600">When the product is back, add it to the stock of the product yourself.</p>}
      <Button type="submit" busy={form.busy}>Save answer</Button>
    </form>
  )
}
