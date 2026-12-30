import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useSearchParams } from 'react-router'
import { Choices } from '../components/Choices'
import { Badge, Button, Card, FormMessage, Input, notify, PageTitle, Select, Textarea, useSubmit } from '../components/ui'
import { api } from '../lib/api'
import { day } from '../lib/format'
import { orderQuery, useSession } from '../lib/queries'
import { SUPPORT_STATUS } from '../lib/support'
import type { Order, Page, Support } from '../lib/types'

const REASONS = {
  RETURN: ['Wrong size', 'Wrong product or colour', 'Damaged or torn', 'Not like the picture', 'Other'],
  COMPLAINT: ['Late delivery', 'Bad quality', 'Wrong product', 'Payment problem', 'Behaviour of the delivery person', 'Other'],
}
const options = (values: string[]) => values.map((v) => ({ value: v, label: v }))

export function SupportPage() {
  const requests = useQuery({ queryKey: ['support'], queryFn: () => api<Support[]>('/account/support') })
  return (
    <>
      <PageTitle>Complaint and return</PageTitle>
      <SupportForm />
      {!!requests.data?.length && (
        <section>
          <h2 className="mb-4 text-xl font-bold">Your requests</h2>
          <ul className="space-y-4">
            {requests.data.map((r) => (
              <li key={r.id} className="rounded-xl border border-stone-200 p-5">
                <p className="flex flex-wrap items-center gap-2"><strong>{r.type === 'RETURN' ? 'Return' : 'Complaint'}: {r.productName}</strong><Badge tone={SUPPORT_STATUS[r.status].tone}>{SUPPORT_STATUS[r.status].label}</Badge></p>
                <p className="text-sm text-stone-600">Order {r.orderNumber}, {day(r.createdAt)}</p>
                <p className="mt-2 break-words"><strong>{r.reason}.</strong> {r.description}</p>
                {r.answer && <p className="mt-3 rounded-lg bg-brand-50 p-3 break-words text-brand-900"><strong>Our answer:</strong> {r.answer}</p>}
              </li>
            ))}
          </ul>
        </section>
      )}
    </>
  )
}

function SupportForm() {
  const client = useQueryClient()
  const [params] = useSearchParams()
  const phone = useSession().data?.user?.phone ?? ''
  const [type, setType] = useState<'COMPLAINT' | 'RETURN'>(params.get('type') === 'RETURN' ? 'RETURN' : 'COMPLAINT')
  const [number, setNumber] = useState(params.get('order') ?? '')
  const [product, setProduct] = useState('')
  const [reason, setReason] = useState('')
  const form = useSubmit()

  const orders = useQuery({ queryKey: ['orders', 'list', 0], queryFn: () => api<Page<Order>>('/orders?page=0') })
  const typed = number.trim().toUpperCase()
  const known = orders.data?.items.find((o) => o.orderNumber === typed)
  const older = useQuery({ ...orderQuery(typed), enabled: !!orders.data && !known && /^DB\d{6}-[A-Z0-9]{6}$/.test(typed) })
  const products = [...new Set((known ?? older.data)?.items.map((i) => i.name))]
  const chosenProduct = products.length === 1 ? products[0] : products.includes(product) ? product : ''

  return (
    <Card title="Tell us what went wrong" className="max-w-2xl">
      <form className="space-y-5" onSubmit={form.onSubmit(async (v, element) => {
        await api('/account/support', 'POST', { ...v, type, orderNumber: typed, productName: chosenProduct, reason })
        element.reset()
        setNumber('')
        setReason('')
        notify('We got your request and will call you')
        await client.invalidateQueries({ queryKey: ['support'] })
      })}>
        <FormMessage>{form.message}</FormMessage>
        <Choices label="Type of request" value={type} onChange={(t) => { setType(t); setReason('') }} options={[{ value: 'COMPLAINT', label: 'Complaint' }, { value: 'RETURN', label: 'Return a product' }]} />
        {type === 'RETURN' && <p className="text-stone-600">You can return a product after it was delivered.</p>}
        <Input label="Order number" value={number} onChange={(e) => setNumber(e.target.value)} list="my-orders" autoComplete="off" placeholder="DB261230-ABC123"
          error={form.fields.orderNumber ?? (older.isError ? 'You have no order with this number' : undefined)} hint="You find it in My orders." />
        <datalist id="my-orders">{orders.data?.items.map((o) => <option key={o.id} value={o.orderNumber}>{day(o.createdAt)}</option>)}</datalist>
        <Select label="Product" value={chosenProduct} onChange={setProduct} options={options(products)} disabled={products.length === 0} error={form.fields.productName} placeholder={products.length ? 'Choose' : 'Write the order number first'} />
        <Select key={type} label="Reason" value={reason} onChange={setReason} options={options(REASONS[type])} error={form.fields.reason} />
        <Textarea label="Description" name="description" maxLength={1000} error={form.fields.description} />
        <Input label="Phone number" name="phone" type="tel" autoComplete="tel" defaultValue={phone} error={form.fields.phone} hint="We call you on this number." />
        <Button type="submit" busy={form.busy}>Send</Button>
      </form>
    </Card>
  )
}
