import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Button, Card, FormMessage, Input, notify, PageTitle, useSubmit, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { catalogQuery } from '../lib/queries'
import type { Settings } from '../lib/types'
import { CouriersCard } from './CouriersCard'

export function SettingsPage() {
  const client = useQueryClient()
  const query = useQuery({ queryKey: ['admin', 'settings'], queryFn: () => api<Settings>('/admin/settings') })
  const form = useSubmit()
  if (!query.data) return <Waiting query={query} />
  const s = query.data
  const money = { type: 'number', min: 0, step: '0.01' }
  return (
    <>
      <PageTitle>Charges and payment</PageTitle>
      <form noValidate className="max-w-3xl space-y-6" onSubmit={form.onSubmit(async (v) => {
        client.setQueryData(['admin', 'settings'], await api<Settings>('/admin/settings', 'PUT', {
          ...v, deliveryInsideDhaka: v.deliveryInsideDhaka || null, deliveryOutsideDhaka: v.deliveryOutsideDhaka || null, onlineChargePercent: v.onlineChargePercent || null,
        }))
        await client.invalidateQueries({ queryKey: catalogQuery.queryKey })
        notify('Settings saved')
      })}>
        <FormMessage>{form.message}</FormMessage>
        <Card title="Delivery charge">
          <p className="mb-3 text-stone-600">For every order without than kapor.</p>
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Inside Dhaka (৳)" name="deliveryInsideDhaka" {...money} defaultValue={s.deliveryInsideDhaka} error={form.fields.deliveryInsideDhaka} hint="For the district Dhaka" />
            <Input label="Outside Dhaka (৳)" name="deliveryOutsideDhaka" {...money} defaultValue={s.deliveryOutsideDhaka} error={form.fields.deliveryOutsideDhaka} hint="For all other districts" />
          </div>
        </Card>
        <Card title="Online payment">
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Online charge (%)" name="onlineChargePercent" {...money} max={20} defaultValue={s.onlineChargePercent} error={form.fields.onlineChargePercent} hint="Added for bKash, Nagad and card. 0 means no charge." className="sm:col-span-2 sm:max-w-xs" />
            <Input label="bKash number" name="bkashNumber" type="tel" defaultValue={s.bkashNumber ?? ''} error={form.fields.bkashNumber} hint="Customers send money to it. Empty turns bKash off." />
            <Input label="Nagad number" name="nagadNumber" type="tel" defaultValue={s.nagadNumber ?? ''} error={form.fields.nagadNumber} hint="Customers send money to it. Empty turns Nagad off." />
          </div>
        </Card>
        <Button type="submit" busy={form.busy}>Save settings</Button>
      </form>
      <CouriersCard />
    </>
  )
}
