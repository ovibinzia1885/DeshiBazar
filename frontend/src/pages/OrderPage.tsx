import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Check } from 'lucide-react'
import { useParams, useSearchParams } from 'react-router'
import { StatusBadge } from '../components/OrderBadges'
import { OrderDetails } from '../components/OrderDetails'
import { Button, ButtonLink, Card, cx, Input, Notice, PageTitle, useSubmit, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { dayAndTime, taka } from '../lib/format'
import { orderQuery, useCatalog } from '../lib/queries'
import type { Order } from '../lib/types'

const STEPS = [['PENDING', 'Ordered'], ['CONFIRMED', 'Confirmed'], ['SHIPPED', 'Shipped'], ['DELIVERED', 'Delivered']]

export function OrderPage() {
  const number = useParams().number!
  const [params] = useSearchParams()
  const order = useQuery(orderQuery(number))
  if (!order.data) return <Waiting query={order} />
  const o = order.data
  const cancelled = o.status.value === 'CANCELLED'
  const waitsForCard = !cancelled && o.paymentMethod.value === 'BANK_CARD' && o.paymentStatus.value === 'UNPAID'
  const step = STEPS.findIndex(([s]) => s === o.status.value)
  return (
    <>
      {params.has('placed') && <Notice tone="green" role="status"><strong>Thank you! Your order is placed.</strong> {o.paymentStatus.value === 'SUBMITTED' ? 'We check your payment and then confirm the order.' : 'We will confirm it soon.'}</Notice>}
      {waitsForCard && (
        <Notice tone="amber" className="flex flex-wrap items-center justify-between gap-3">
          <span>{params.get('payment') === 'failed' ? 'The payment did not work.' : 'This order is not paid yet.'} You can try again.</span>
          <ButtonLink small to={`/pay/${number}`}>Pay {taka(o.total)}</ButtonLink>
        </Notice>
      )}
      <div className="flex flex-wrap items-center gap-3"><PageTitle>{`Order ${o.orderNumber}`}</PageTitle><StatusBadge order={o} /></div>
      <p className="-mt-4 text-stone-600">{dayAndTime(o.createdAt)}</p>
      {!cancelled && (
        <ol className="grid grid-cols-4 gap-2">
          {STEPS.map(([status, label], i) => (
            <li key={status} className={cx('border-t-4 pt-2 text-sm sm:text-base', i <= step ? 'border-brand-600 font-semibold text-brand-700' : 'border-stone-200 text-stone-500')}>
              {i <= step && <Check className="mr-1 inline size-4" aria-label="Done" />}{label}
            </li>
          ))}
        </ol>
      )}
      {o.paymentStatus.value === 'REJECTED' && !cancelled && <NewTransaction order={o} />}
      <OrderDetails order={o} />
      <div className="flex flex-wrap gap-3">
        <ButtonLink look="outline" to={`/support?type=COMPLAINT&order=${o.orderNumber}`}>Make a complaint</ButtonLink>
        {o.status.value === 'DELIVERED' && <ButtonLink look="outline" to={`/support?type=RETURN&order=${o.orderNumber}`}>Return a product</ButtonLink>}
        <ButtonLink to="/products">Continue shopping</ButtonLink>
      </div>
    </>
  )
}

function NewTransaction({ order }: { order: Order }) {
  const client = useQueryClient()
  const number = useCatalog().data?.payments.find((p) => p.method === order.paymentMethod.value)?.number
  const form = useSubmit()
  return (
    <Card title="We could not find your payment">
      <p className="mb-4">Please check the transaction ID of the {taka(order.total)} that you sent{number && ` to ${number}`}, and write it again.</p>
      <form className="flex flex-col items-start gap-4" onSubmit={form.onSubmit(async (v) => {
        client.setQueryData(orderQuery(order.orderNumber).queryKey, await api<Order>(`/orders/${order.orderNumber}/transaction`, 'POST', v))
      })}>
        <Input label="Transaction ID" name="transactionId" autoComplete="off" maxLength={12} error={form.fields.transactionId ?? form.message} />
        <Button type="submit" busy={form.busy}>Send</Button>
      </form>
    </Card>
  )
}
