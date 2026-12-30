import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useState } from 'react'
import { AddressForm } from '../components/AddressForm'
import { Badge, Button, ConfirmButton, Dialog, Empty, PageTitle, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { addressesQuery } from '../lib/queries'
import type { Address } from '../lib/types'

export function AddressesPage() {
  const client = useQueryClient()
  const addresses = useQuery(addressesQuery)
  const [editing, setEditing] = useState<Address | 'new' | null>(null)
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <PageTitle>My addresses</PageTitle>
        <Button onClick={() => setEditing('new')}><Plus className="size-5" aria-hidden />Add address</Button>
      </div>
      {!addresses.data ? <Waiting query={addresses} /> : addresses.data.length === 0 ? <Empty title="No address saved" text="Save an address once, and choose it at every order." /> : (
        <ul className="grid gap-4 md:grid-cols-2">
          {addresses.data.map((a) => (
            <li key={a.id} className="flex flex-col rounded-xl border border-stone-200 p-5">
              <p className="flex items-center gap-2 text-lg font-bold">{a.label}{a.defaultAddress && <Badge tone="green">Default</Badge>}</p>
              <p className="mt-2 font-medium">{a.recipientName}</p>
              <p>{a.phone}</p>
              <p className="mb-4 text-stone-600">{[a.details, a.area, a.district].filter(Boolean).join(', ')}</p>
              <div className="mt-auto flex gap-2">
                <Button look="outline" small onClick={() => setEditing(a)}>Change</Button>
                <ConfirmButton look="quiet" small title={`Delete "${a.label}"?`} text="Your old orders keep this address." action="Delete" onConfirm={async () => {
                  await api(`/account/addresses/${a.id}`, 'DELETE')
                  await client.invalidateQueries({ queryKey: addressesQuery.queryKey })
                }}>Delete</ConfirmButton>
              </div>
            </li>
          ))}
        </ul>
      )}
      <Dialog open={editing !== null} onClose={() => setEditing(null)} title={editing === 'new' ? 'New address' : 'Change address'}>
        {editing && <AddressForm address={editing === 'new' ? undefined : editing} onSaved={() => setEditing(null)} />}
      </Dialog>
    </>
  )
}
