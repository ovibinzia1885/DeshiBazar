import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { PaymentBadge, StatusBadge } from '../components/OrderBadges'
import { ButtonLink, Empty, Pager, PageTitle, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { day, taka } from '../lib/format'
import type { Order, Page } from '../lib/types'

export function OrdersPage() {
  const [page, setPage] = useState(0)
  const orders = useQuery({ queryKey: ['orders', 'list', page], queryFn: () => api<Page<Order>>(`/orders?page=${page}`) })
  return (
    <>
      <PageTitle>My orders</PageTitle>
      {!orders.data ? <Waiting query={orders} /> : orders.data.total === 0 ? (
        <Empty title="You have no orders yet"><ButtonLink to="/products">Continue shopping</ButtonLink></Empty>
      ) : (
        <ul className="space-y-4">
          {orders.data.items.map((o) => (
            <li key={o.id} className="relative grid gap-2 rounded-xl border border-stone-200 p-5 hover:border-brand-600 sm:grid-cols-[1fr_auto]">
              <div>
                <Link to={`/orders/${o.orderNumber}`} className="text-lg font-bold after:absolute after:inset-0">{o.orderNumber}</Link>
                <p className="text-stone-600">{day(o.createdAt)}, {o.items.map((i) => i.name).join(', ')}</p>
              </div>
              <div className="flex flex-wrap items-center gap-2 sm:justify-end"><StatusBadge order={o} /><PaymentBadge order={o} /><strong className="text-lg">{taka(o.total)}</strong></div>
            </li>
          ))}
        </ul>
      )}
      <Pager page={page} pages={orders.data?.pages ?? 0} onChange={setPage} />
    </>
  )
}
