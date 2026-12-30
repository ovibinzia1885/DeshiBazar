import { useQuery, useQueryClient } from '@tanstack/react-query'
import { CreditCard } from 'lucide-react'
import { Navigate, useNavigate, useParams } from 'react-router'
import { Button, ButtonLink, Card, FormMessage, Notice, PageTitle, useSubmit, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { taka } from '../lib/format'
import { orderQuery } from '../lib/queries'
import type { Order } from '../lib/types'

/** Stands in for the page of a payment provider. It never asks for card data. */
export function CardTestPage() {
  const number = useParams().number!
  const navigate = useNavigate()
  const client = useQueryClient()
  const order = useQuery(orderQuery(number))
  const form = useSubmit()
  if (!order.data) return <Waiting query={order} />
  if (order.data.paymentMethod.value !== 'BANK_CARD' || order.data.paymentStatus.value !== 'UNPAID') return <Navigate replace to={`/orders/${number}`} />
  return (
    <div className="mx-auto max-w-lg space-y-5">
      <PageTitle>Card payment</PageTitle>
      <Notice tone="amber"><strong>This is a test page.</strong> No money is taken. The real card page comes here when the shop has an account with a payment provider.</Notice>
      <Card>
        <p className="flex items-center gap-3 text-stone-600"><CreditCard className="size-6" aria-hidden />Order {number}</p>
        <p className="my-4 text-4xl font-bold">{taka(order.data.total)}</p>
        <FormMessage>{form.message}</FormMessage>
        <div className="mt-4 grid gap-3">
          <Button busy={form.busy} onClick={() => form.run(async () => {
            const paid = await api<Order>(`/orders/${number}/test-card-payment`, 'POST', { success: true })
            navigate(`/orders/${number}?placed=1`, { replace: true })
            client.setQueryData(orderQuery(number).queryKey, paid)
          })}>Test: payment works</Button>
          <ButtonLink look="outline" to={`/orders/${number}?payment=failed`}>Test: payment fails</ButtonLink>
        </div>
      </Card>
    </div>
  )
}
