import { useQuery } from '@tanstack/react-query'
import { ArrowLeft, Trash2 } from 'lucide-react'
import { Link } from 'react-router'
import { CourierCharges } from '../components/CourierCharges'
import { ProductImage } from '../components/ProductCard'
import { ButtonLink, Card, Empty, notifyError, PageTitle, Quantity, Waiting } from '../components/ui'
import { taka } from '../lib/format'
import { cartQuery, useCartChange, useCatalog } from '../lib/queries'

export function CartPage() {
  const cart = useQuery(cartQuery)
  const change = useCartChange()
  const { data: catalog } = useCatalog()
  if (!cart.data) return <Waiting query={cart} />
  const { lines, subtotal, canCheckout, hasFabric } = cart.data
  if (lines.length === 0) {
    return <><PageTitle>Your cart</PageTitle><div className="mt-6"><Empty title="Your cart is empty" text="Find something you like and put it in the cart."><ButtonLink to="/products">Continue shopping</ButtonLink></Empty></div></>
  }
  return (
    <div className="space-y-6">
      <PageTitle>Your cart</PageTitle>
      <div className="grid items-start gap-8 lg:grid-cols-[1fr_22rem]">
        <ul className="divide-y divide-stone-200 border-y border-stone-200">
          {lines.map((l) => (
            <li key={l.id} className="grid grid-cols-[5.5rem_1fr] gap-4 py-5 sm:grid-cols-[6.5rem_1fr_auto]">
              <ProductImage src={l.image} alt="" />
              <div className="min-w-0">
                <Link to={`/product/${l.productId}`} className="font-semibold hover:text-brand-700 hover:underline">{l.name}</Link>
                <p className="text-sm text-stone-600">{l.options}</p>
                <p className="text-sm text-stone-600">{taka(l.unitPrice)} each</p>
                {!l.available && <p className="mt-1 font-medium text-red-700">Not enough in stock. Lower the quantity or remove it.</p>}
                <div className="mt-3 flex items-center gap-2">
                  <Quantity label={`Quantity of ${l.name}`} value={l.quantity} disabled={change.isPending}
                    onChange={(quantity) => quantity !== l.quantity && change.mutate({ path: `/${l.id}`, method: 'PUT', body: { quantity } }, { onError: notifyError })} />
                  <button type="button" aria-label={`Remove ${l.name}`} disabled={change.isPending} onClick={() => change.mutate({ path: `/${l.id}`, method: 'DELETE' }, { onError: notifyError })}
                    className="grid size-11 place-items-center rounded-lg text-stone-600 hover:bg-red-50 hover:text-red-700"><Trash2 className="size-5" aria-hidden /></button>
                </div>
              </div>
              <p className="text-lg font-bold max-sm:col-start-2">{taka(l.lineTotal)}</p>
            </li>
          ))}
        </ul>
        <Card title="Summary" className="lg:sticky lg:top-36">
          <p className="flex justify-between text-lg"><span>Products</span><strong>{taka(subtotal)}</strong></p>
          {catalog && hasFabric && catalog.couriers.length > 0 ? (
            <div className="mt-3 text-stone-600"><p className="text-sm">Than kapor is sent by courier. You choose one on the next page.</p><CourierCharges couriers={catalog.couriers} /></div>
          ) : catalog && <p className="mt-2 text-sm text-stone-600">Delivery: {taka(catalog.deliveryInsideDhaka)} inside Dhaka, {taka(catalog.deliveryOutsideDhaka)} outside Dhaka. It is added on the next page.</p>}
          <div className="mt-5 grid gap-3">
            {canCheckout ? <ButtonLink to="/checkout">Go to checkout</ButtonLink> : <p className="rounded-lg bg-red-50 p-3 text-red-900">Please fix the items marked in red first.</p>}
            <ButtonLink look="outline" to="/products"><ArrowLeft className="size-4" aria-hidden />Continue shopping</ButtonLink>
          </div>
        </Card>
      </div>
    </div>
  )
}
