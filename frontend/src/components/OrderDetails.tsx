import { Link } from 'react-router'
import { taka } from '../lib/format'
import type { Order } from '../lib/types'
import { PaymentBadge } from './OrderBadges'
import { ProductImage } from './ProductCard'
import { Card } from './ui'

/** The products, amounts and address of an order, for the customer and the admin. */
export function OrderDetails({ order }: { order: Order }) {
  return (
    <div className="grid items-start gap-6 xl:grid-cols-[1fr_20rem]">
      <Card title="Products">
        <ul className="divide-y divide-stone-200">
          {order.items.map((i, n) => (
            <li key={n} className="grid grid-cols-[4rem_1fr_auto] gap-4 py-3 first:pt-0">
              <ProductImage src={i.image} alt="" />
              <div><Link to={`/product/${i.productId}`} className="font-semibold hover:underline">{i.name}</Link><p className="text-sm text-stone-600">{i.options}</p><p className="text-sm text-stone-600">{i.quantity} × {taka(i.unitPrice)}</p></div>
              <p className="font-semibold">{taka(i.lineTotal)}</p>
            </li>
          ))}
        </ul>
        <dl className="mt-2 space-y-2 border-t border-stone-200 pt-4 [&>div]:flex [&>div]:justify-between">
          <div><dt>Products</dt><dd>{taka(order.subtotal)}</dd></div>
          <div><dt>Delivery{order.courier && ` (${order.courier})`}</dt><dd>{taka(order.deliveryFee)}</dd></div>
          {order.onlineCharge > 0 && <div><dt>Online charge</dt><dd>{taka(order.onlineCharge)}</dd></div>}
          <div className="text-xl font-bold"><dt>Total</dt><dd>{taka(order.total)}</dd></div>
        </dl>
      </Card>
      <div className="space-y-6">
        <Card title="Payment">
          <p className="flex items-center justify-between gap-2">{order.paymentMethod.label}<PaymentBadge order={order} /></p>
          {order.transactionId && <p className="mt-2 text-sm break-all text-stone-600">Transaction {order.transactionId}</p>}
        </Card>
        <Card title="Delivery">
          <p className="font-semibold">{order.recipientName}</p>
          <p>{order.phone}</p>
          <p>{[order.address, order.area, order.district].filter(Boolean).join(', ')}</p>
          {order.courier && <p className="mt-2 font-medium">Courier: {order.courier}</p>}
          {order.note && <p className="mt-2 text-stone-600">Note: {order.note}</p>}
        </Card>
      </div>
    </div>
  )
}
