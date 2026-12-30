import { useQueryClient } from '@tanstack/react-query'
import { api } from '../lib/api'
import { addressesQuery, useCatalog, useSession } from '../lib/queries'
import type { Address } from '../lib/types'
import { Button, FormMessage, Input, Select, Textarea, useSubmit } from './ui'

export function AddressForm({ address, onSaved }: { address?: Address; onSaved: (saved: Address) => void }) {
  const client = useQueryClient()
  const user = useSession().data?.user
  const districts = useCatalog().data?.districts ?? []
  const form = useSubmit()
  return (
    <form noValidate className="grid gap-4 sm:grid-cols-2" onSubmit={form.onSubmit(async (v) => {
      const saved = await api<Address>('/account/addresses' + (address ? `/${address.id}` : ''), address ? 'PUT' : 'POST',
        { ...v, defaultAddress: v.defaultAddress === 'on' })
      await client.invalidateQueries({ queryKey: addressesQuery.queryKey })
      onSaved(saved)
    })}>
      <div className="col-span-full empty:hidden"><FormMessage>{form.message}</FormMessage></div>
      <Input required label="Name of this address" name="label" defaultValue={address?.label ?? 'Home'} error={form.fields.label} hint="For example Home or Office" className="col-span-full" />
      <Input required label="Receiver" name="recipientName" autoComplete="name" defaultValue={address?.recipientName ?? user?.name} error={form.fields.recipientName} />
      <Input required label="Phone" name="phone" type="tel" autoComplete="tel" defaultValue={address?.phone ?? user?.phone ?? ''} error={form.fields.phone} />
      <Select required label="District" name="district" defaultValue={address?.district} options={districts.map((d) => ({ value: d, label: d }))} error={form.fields.district} />
      <Input required label="Area or thana" name="area" defaultValue={address?.area} error={form.fields.area} placeholder="Dhanmondi" />
      <Textarea required label="House, road and details" name="details" rows={2} autoComplete="street-address" defaultValue={address?.details} error={form.fields.details} placeholder="House 12, Road 5, near the mosque" className="col-span-full" />
      <label className="col-span-full flex min-h-11 items-center gap-3">
        <input type="checkbox" name="defaultAddress" defaultChecked={address?.defaultAddress} className="size-5 accent-brand-600" />Use this address by default
      </label>
      <Button type="submit" busy={form.busy} className="col-span-full">Save address</Button>
    </form>
  )
}
