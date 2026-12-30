import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { AddressForm } from '../components/AddressForm'
import { Choices } from '../components/Choices'
import { Badge, Button, ButtonLink, Card, Dialog, Empty, FormMessage, Input, Notice, PageTitle, Textarea, useSubmit, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { onlineCharge, sum, taka } from '../lib/format'
import { addressesQuery, cartQuery, catalogQuery, orderQuery, sessionQuery } from '../lib/queries'
import type { Courier, Order, PaymentMethod } from '../lib/types'

export function CheckoutPage() {
  const navigate = useNavigate()
  const client = useQueryClient()
  const cart = useQuery({ ...cartQuery, refetchOnMount: 'always' })
  const addresses = useQuery(addressesQuery)
  const catalog = useQuery({ ...catalogQuery, refetchOnMount: 'always' })
  const [chosenAddress, setAddress] = useState<number | null>(null)
  const [chosenCourier, setCourier] = useState<number | null>(null)
  const [method, setMethod] = useState<PaymentMethod | null>(null)
  const [adding, setAdding] = useState(false)
  const form = useSubmit()

  const loading = [cart, addresses, catalog].find((q) => !q.data)
  if (loading || !cart.data || !addresses.data || !catalog.data) return <Waiting query={loading ?? cart} />
  if (cart.data.lines.length === 0) return <Empty page title="Your cart is empty"><ButtonLink to="/products">Continue shopping</ButtonLink></Empty>

  const address = addresses.data.find((a) => a.id === chosenAddress) ?? addresses.data[0]
  const payment = catalog.data.payments.find((p) => p.method === method)
  const { subtotal } = cart.data
  const inside = address?.district === 'Dhaka'
  // Than kapor is delivered by a courier of the customer's choice, everything else for the normal charge.
  const couriers = cart.data.hasFabric ? catalog.data.couriers : []
  const courier = couriers.find((c) => c.id === chosenCourier)
  const chargeOf = (c: Courier) => (inside ? c.insideDhaka : c.outsideDhaka)
  const delivery = !address ? null : couriers.length ? (courier ? chargeOf(courier) : null) : inside ? catalog.data.deliveryInsideDhaka : catalog.data.deliveryOutsideDhaka
  const charge = payment?.online ? onlineCharge(subtotal, catalog.data.onlineChargePercent) : 0
  const total = sum(subtotal, delivery ?? 0, charge)

  return (
    <form className="space-y-6" onSubmit={form.onSubmit(async (v) => {
      try {
        const order = await api<Order>('/orders', 'POST', { addressId: address?.id ?? null, note: v.note, paymentMethod: method, transactionId: v.transactionId, courierId: courier?.id ?? null, expectedTotal: total })
        client.setQueryData(orderQuery(order.orderNumber).queryKey, order)
        navigate(method === 'BANK_CARD' ? `/pay/${order.orderNumber}` : `/orders/${order.orderNumber}?placed=1`, { replace: true })
        void client.invalidateQueries({ queryKey: cartQuery.queryKey, refetchType: 'none' })
        void client.invalidateQueries({ queryKey: sessionQuery.queryKey })
        void client.invalidateQueries({ queryKey: ['orders'], refetchType: 'none' })
        void client.invalidateQueries({ queryKey: ['product'], refetchType: 'none' })
      } catch (e) {
        // Prices, stock or charges may have changed: show the new ones.
        void client.invalidateQueries({ queryKey: cartQuery.queryKey })
        void client.invalidateQueries({ queryKey: catalogQuery.queryKey })
        throw e
      }
    })}>
      <PageTitle>Checkout</PageTitle>
      <div className="grid items-start gap-6 lg:grid-cols-[1fr_24rem]">
        <div className="space-y-6">
          <Card title="Delivery address *" action={<Button look="outline" small onClick={() => setAdding(true)}><Plus className="size-4" aria-hidden />Add address</Button>}>
            {addresses.data.length === 0 ? <p className="text-stone-600">Add an address, so that we know where to deliver.</p> : (
              <Choices wide label="Delivery address" value={address.id} onChange={setAddress} options={addresses.data.map((a) => ({
                value: a.id,
                label: <><strong>{a.label}</strong><span className="block">{a.recipientName}, {a.phone}</span><span className="block text-stone-600">{[a.details, a.area, a.district].filter(Boolean).join(', ')}</span></>,
              }))} />
            )}
            {form.fields.addressId && <p className="mt-2 font-medium text-red-700">{form.fields.addressId}</p>}
          </Card>
          {couriers.length > 0 && (
            <Card title="Courier service *">
              <p className="mb-3 text-stone-600">Your order has than kapor. The delivery charge depends on the courier.</p>
              <Choices wide label="Courier service" value={courier?.id ?? null} onChange={setCourier} options={couriers.map((c) => ({
                value: c.id,
                label: <span className="flex justify-between gap-4"><strong>{c.name}</strong><span>{address ? taka(chargeOf(c)) : `${taka(c.insideDhaka)} / ${taka(c.outsideDhaka)}`}</span></span>,
              }))} />
              {!courier && form.fields.courierId && <p className="mt-2 font-medium text-red-700">{form.fields.courierId}</p>}
            </Card>
          )}
          <Card title="How do you want to pay? *">
            <Choices wide label="Payment" value={method} onChange={setMethod} options={catalog.data.payments.map((p) => ({
              value: p.method, disabled: !p.available,
              label: <span className="flex flex-wrap items-center gap-x-3 gap-y-1"><strong>{p.label}</strong>{!p.available && <span className="text-sm">Not available yet</span>}{p.available && p.test && <Badge tone="amber">Test only</Badge>}</span>,
            }))} />
            {form.fields.paymentMethod && <p className="mt-2 font-medium text-red-700">{form.fields.paymentMethod}</p>}
            {payment?.mobile && (
              <div className="mt-4 space-y-4">
                <Notice tone="green">Send <strong>{taka(total)}</strong> to the {payment.label} number <strong className="whitespace-nowrap select-all">{payment.number}</strong> with "Send Money". Then write the transaction ID from the message here. We check it before we send your order.</Notice>
                <Input label="Transaction ID" name="transactionId" autoComplete="off" maxLength={12} error={form.fields.transactionId} placeholder="9F7G5H2K1L" />
              </div>
            )}
            {payment?.test && <Notice tone="amber" className="mt-4">Card payment is only a test for now. No money is taken, and you do not enter a card number.</Notice>}
          </Card>
          <Card><Textarea label="Note for the delivery (optional)" name="note" rows={2} maxLength={300} error={form.fields.note} /></Card>
        </div>
        <Card title="Your order" className="lg:sticky lg:top-36">
          <ul className="space-y-3 border-b border-stone-200 pb-4">
            {cart.data.lines.map((l) => <li key={l.id} className="flex justify-between gap-4"><span>{l.quantity} × {l.name}<span className="block text-sm text-stone-600">{l.options}</span></span><span className="font-medium">{taka(l.lineTotal)}</span></li>)}
          </ul>
          <dl className="space-y-2 py-4 [&>div]:flex [&>div]:justify-between">
            <div><dt>Products</dt><dd>{taka(subtotal)}</dd></div>
            <div><dt>Delivery{address && ` (${inside ? 'inside' : 'outside'} Dhaka)`}</dt><dd>{delivery !== null ? taka(delivery) : address ? 'Choose courier' : 'Add address'}</dd></div>
            {charge > 0 && <div><dt>Online charge ({catalog.data.onlineChargePercent}%)</dt><dd>{taka(charge)}</dd></div>}
            <div className="border-t border-stone-200 pt-3 text-xl font-bold"><dt>Total</dt><dd>{taka(total)}</dd></div>
          </dl>
          <FormMessage>{courier && form.fields.courierId ? '' : form.message}</FormMessage>
          <Button type="submit" busy={form.busy} disabled={!cart.data.canCheckout} className="mt-3 w-full">{method === 'BANK_CARD' ? 'Order and pay' : 'Place order'}</Button>
          {!cart.data.canCheckout && <p className="mt-3 text-red-700">Some items are not in stock any more. Please check your cart.</p>}
        </Card>
      </div>
      <Dialog open={adding} onClose={() => setAdding(false)} title="New address">
        <AddressForm onSaved={(a) => { setAddress(a.id); setAdding(false) }} />
      </Dialog>
    </form>
  )
}
