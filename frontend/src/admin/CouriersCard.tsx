import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Badge, Button, Card, ConfirmButton, Dialog, FormMessage, Input, useSubmit, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { taka } from '../lib/format'
import { catalogQuery } from '../lib/queries'
import type { Courier } from '../lib/types'

/** The couriers that a customer with than kapor in the cart can choose from. */
export function CouriersCard() {
  const client = useQueryClient()
  const couriers = useQuery({ queryKey: ['admin', 'couriers'], queryFn: () => api<Courier[]>('/admin/couriers') })
  const [editing, setEditing] = useState<Partial<Courier> | null>(null)
  const form = useSubmit()
  if (!couriers.data) return <Waiting query={couriers} />
  const money = { type: 'number', min: 0, step: '0.01' }
  async function refresh() {
    await client.invalidateQueries({ queryKey: ['admin', 'couriers'] })
    await client.invalidateQueries({ queryKey: catalogQuery.queryKey })
  }
  return (
    <Card title="Couriers for than kapor" className="max-w-3xl" action={<Button small look="outline" onClick={() => setEditing({ active: true })}>Add courier</Button>}>
      <p className="mb-3 text-stone-600">An order with than kapor has the charge of the courier that the customer chooses. Without an active courier it has the normal delivery charge.</p>
      <ul className="divide-y divide-stone-100">
        {couriers.data.map((c) => (
          <li key={c.id} className="flex flex-wrap items-center gap-2 py-2">
            <span className="mr-auto"><strong>{c.name}</strong> {!c.active && <Badge>Off</Badge>}<span className="block text-sm text-stone-600">Inside Dhaka {taka(c.insideDhaka)}, outside Dhaka {taka(c.outsideDhaka)}</span></span>
            <Button small look="quiet" aria-label={`Change ${c.name}`} onClick={() => setEditing(c)}>Change</Button>
            <ConfirmButton small look="quiet" aria-label={`Delete ${c.name}`} title={`Delete "${c.name}"?`} text="Old orders keep the name and the charge." action="Delete" onConfirm={async () => { await api(`/admin/couriers/${c.id}`, 'DELETE'); await refresh() }}>Delete</ConfirmButton>
          </li>
        ))}
      </ul>
      <Dialog open={!!editing} onClose={() => setEditing(null)} title={editing?.id ? 'Change courier' : 'New courier'}>
        <form noValidate className="space-y-4" onSubmit={form.onSubmit(async (v) => {
          await api('/admin/couriers' + (editing!.id ? `/${editing!.id}` : ''), editing!.id ? 'PUT' : 'POST',
            { name: v.name, insideDhaka: v.insideDhaka || null, outsideDhaka: v.outsideDhaka || null, active: v.active === 'on' })
          await refresh()
          setEditing(null)
        })}>
          <FormMessage>{form.message}</FormMessage>
          <Input label="Name" name="name" maxLength={40} defaultValue={editing?.name} error={form.fields.name} placeholder="For example RedX" />
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Inside Dhaka (৳)" name="insideDhaka" {...money} defaultValue={editing?.insideDhaka} error={form.fields.insideDhaka} />
            <Input label="Outside Dhaka (৳)" name="outsideDhaka" {...money} defaultValue={editing?.outsideDhaka} error={form.fields.outsideDhaka} />
          </div>
          <label className="flex min-h-11 items-center gap-3"><input type="checkbox" name="active" defaultChecked={editing?.active} className="size-5 accent-brand-600" />Customers can choose this courier</label>
          <Button type="submit" busy={form.busy}>Save courier</Button>
        </form>
      </Dialog>
    </Card>
  )
}
