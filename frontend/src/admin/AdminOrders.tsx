import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router'
import { PaymentBadge, StatusBadge } from '../components/OrderBadges'
import { OrderDetails } from '../components/OrderDetails'
import { Button, Card, ConfirmButton, Empty, notifyError, Pager, PageTitle, Select, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { dayAndTime, taka } from '../lib/format'
import type { Choice, Order, Page } from '../lib/types'
import { Table } from './Table'

const FILTER = [['ALL', 'All orders'], ['PENDING', 'Pending'], ['CONFIRMED', 'Confirmed'], ['SHIPPED', 'Shipped'], ['DELIVERED', 'Delivered'], ['CANCELLED', 'Cancelled']]
  .map(([value, label]) => ({ value, label }))

export function OrderTable({ orders }: { orders: Order[] }) {
  return (
    <Table head={['Order', 'Date', 'Customer', 'Total', 'Status', 'Payment']}>
      {orders.map((o) => (
        <tr key={o.id}>
          <td><Link to={`/admin/orders/${o.id}`} className="font-semibold whitespace-nowrap text-brand-700 underline">{o.orderNumber}</Link></td>
          <td className="whitespace-nowrap">{dayAndTime(o.createdAt)}</td><td>{o.customerName}</td><td>{taka(o.total)}</td>
          <td><StatusBadge order={o} /></td><td className="whitespace-nowrap">{o.paymentMethod.label} <PaymentBadge order={o} /></td>
        </tr>
      ))}
    </Table>
  )
}

export function AdminOrdersPage() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') ?? 'ALL'
  const page = Number(params.get('page') ?? 0)
  const filter = status === 'ALL' ? '' : `&status=${encodeURIComponent(status)}`
  const orders = useQuery({ queryKey: ['admin', 'orders', status, page], queryFn: () => api<Page<Order>>(`/admin/orders?page=${page}${filter}`) })
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <PageTitle>Orders</PageTitle>
        <Select hideLabel label="Status" className="w-48" value={status} options={FILTER} onChange={(v) => setParams(v === 'ALL' ? {} : { status: v })} />
      </div>
      {!orders.data ? <Waiting query={orders} /> : orders.data.items.length ? <OrderTable orders={orders.data.items} /> : <Empty title="No orders here" />}
      <Pager page={page} pages={orders.data?.pages ?? 0} onChange={(p) => setParams({ ...(status !== 'ALL' && { status }), page: String(p) })} />
    </>
  )
}

export function AdminOrderPage() {
  const id = useParams().id!
  const client = useQueryClient()
  const key = ['admin', 'order', id]
  const order = useQuery({ queryKey: key, queryFn: () => api<Order>(`/admin/orders/${id}`) })
  const [busy, setBusy] = useState(false)
  if (!order.data) return <Waiting query={order} />
  const o = order.data

  async function change(what: 'status' | 'payment', to: Choice) {
    client.setQueryData(key, await api<Order>(`/admin/orders/${id}/${what}`, 'PUT', { status: to.value }))
    void client.invalidateQueries({ queryKey: ['admin'], predicate: (q) => q.queryKey[1] !== 'order' })
  }
  const click = async (what: 'status' | 'payment', to: Choice) => {
    setBusy(true)
    try {
      await change(what, to)
    } catch (e) {
      notifyError(e)
    } finally {
      setBusy(false)
    }
  }
  const waits = o.paymentMethod.value !== 'CASH_ON_DELIVERY' && o.paymentStatus.value !== 'PAID' && o.status.value === 'PENDING'
  return (
    <>
      <Link to="/admin/orders" className="inline-block text-brand-700 underline">All orders</Link>
      <div className="flex flex-wrap items-center gap-3"><PageTitle>{`Order ${o.orderNumber}`}</PageTitle><StatusBadge order={o} /></div>
      <p className="-mt-4 text-stone-600">{dayAndTime(o.createdAt)}, {[o.customerName, o.customerEmail].filter(Boolean).join(", ")}</p>
      {(o.nextPaymentStatuses.length > 0 || o.nextStatuses.length > 0) && (
        <Card title="What to do next">
          {o.paymentStatus.value === 'SUBMITTED' && <p className="mb-3">Look in your {o.paymentMethod.label} app for {taka(o.total)} with transaction ID <strong className="select-all">{o.transactionId}</strong>.</p>}
          {waits && o.paymentStatus.value !== 'SUBMITTED' && <p className="mb-3 text-stone-600">The customer has not paid yet. You can confirm the order after the payment.</p>}
          <div className="flex flex-wrap gap-3">
            {o.nextPaymentStatuses.map((s) => <Button key={s.value} busy={busy} look={s.value === 'REJECTED' ? 'outline' : 'primary'} onClick={() => click('payment', s)}>{s.value === 'PAID' ? 'Payment received' : s.label}</Button>)}
            {o.nextStatuses.map((s) => s.value === 'CANCELLED' ? (
              <ConfirmButton key={s.value} look="outline" title="Cancel this order?" text="The products go back into stock. A cancelled order cannot be opened again." action="Cancel order" onConfirm={() => change('status', s)}>Cancel order</ConfirmButton>
            ) : <Button key={s.value} busy={busy} onClick={() => click('status', s)}>Mark as {s.label.toLowerCase()}</Button>)}
          </div>
        </Card>
      )}
      <OrderDetails order={o} />
    </>
  )
}
