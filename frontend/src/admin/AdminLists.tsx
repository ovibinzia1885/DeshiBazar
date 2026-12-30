import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { Card, ConfirmButton, cx, Empty, Notice, Pager, PageTitle, Stars, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { day } from '../lib/format'
import type { Customer, Dashboard, Page, Review } from '../lib/types'
import { OrderTable } from './AdminOrders'
import { Table } from './Table'

export function DashboardPage() {
  const query = useQuery({ queryKey: ['admin', 'dashboard'], queryFn: () => api<Dashboard>('/admin/dashboard') })
  if (!query.data) return <Waiting query={query} />
  const d = query.data
  const todo = [
    { n: d.pendingOrders, label: 'New orders to confirm', to: '/admin/orders?status=PENDING' },
    { n: d.paymentsToCheck, label: 'Payments to check', to: '/admin/orders' },
    { n: d.openRequests, label: 'New complaints and returns', to: '/admin/support' },
  ]
  return (
    <>
      <PageTitle>Dashboard</PageTitle>
      {d.defaultPassword && <Notice tone="red" role="alert">The admin account still has the password from the README, which other people may know. <Link to="/profile" className="font-semibold underline">Change it now</Link>.</Notice>}
      <div className="grid gap-4 sm:grid-cols-3">
        {todo.map((t) => (
          <Link key={t.label} to={t.to} className={cx('rounded-xl border p-5 hover:border-brand-600', t.n ? 'border-holud-400 bg-holud-100' : 'border-stone-200 bg-white')}>
            <span className="block text-4xl font-bold">{t.n}</span>{t.label}
          </Link>
        ))}
      </div>
      <p className="text-stone-600">{d.products} products, {d.orders} orders and {d.customers} customers in total.</p>
      <Card title="Latest orders">{d.latestOrders.length ? <OrderTable orders={d.latestOrders} /> : <p className="text-stone-600">No orders yet.</p>}</Card>
    </>
  )
}

export function CustomersPage() {
  const [page, setPage] = useState(0)
  const query = useQuery({ queryKey: ['admin', 'customers', page], queryFn: () => api<Page<Customer>>(`/admin/customers?page=${page}`) })
  return (
    <>
      <PageTitle>Customers</PageTitle>
      {!query.data ? <Waiting query={query} /> : (
        <Table head={['Name', 'Username', 'Email', 'Phone', 'Since']}>
          {query.data.items.map((c) => <tr key={c.id}><td className="font-semibold">{c.name}</td><td>{c.username}</td><td>{c.email ?? 'Not given'}</td><td>{c.phone ?? 'Not given'}</td><td className="whitespace-nowrap">{day(c.createdAt)}</td></tr>)}
        </Table>
      )}
      <Pager page={page} pages={query.data?.pages ?? 0} onChange={setPage} />
    </>
  )
}

export function ReviewsPage() {
  const client = useQueryClient()
  const [page, setPage] = useState(0)
  const query = useQuery({ queryKey: ['admin', 'reviews', page], queryFn: () => api<Page<Review>>(`/admin/reviews?page=${page}`) })
  return (
    <>
      <PageTitle>Reviews</PageTitle>
      {!query.data ? <Waiting query={query} /> : query.data.total === 0 ? <Empty title="No reviews yet" text="Customers can review a product after it was delivered." /> : (
        <ul className="space-y-3">
          {query.data.items.map((r) => (
            <li key={r.id} className="flex flex-wrap items-start justify-between gap-3 rounded-xl border border-stone-200 bg-white p-4">
              <div className="min-w-0">
                <Link to={`/product/${r.productId}`} className="font-semibold hover:underline">{r.productName}</Link>
                <p className="flex flex-wrap items-center gap-2 text-sm text-stone-600"><Stars rating={r.rating} />{r.customerName}, {day(r.createdAt)}</p>
                <p className="mt-1 max-w-prose break-words">{r.comment}</p>
              </div>
              <ConfirmButton small look="outline" title="Delete this review?" text="It cannot be restored." action="Delete" onConfirm={async () => {
                await api(`/admin/reviews/${r.id}`, 'DELETE')
                await client.invalidateQueries({ queryKey: ['admin', 'reviews'] })
              }}>Delete</ConfirmButton>
            </li>
          ))}
        </ul>
      )}
      <Pager page={page} pages={query.data?.pages ?? 0} onChange={setPage} />
    </>
  )
}
