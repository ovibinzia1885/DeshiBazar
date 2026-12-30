import { taka } from '../lib/format'
import type { Courier } from '../lib/types'

/** What each courier asks for the delivery of than kapor. */
export function CourierCharges({ couriers }: { couriers: Courier[] }) {
  return (
    <table className="mt-2 w-full text-left text-sm [&_td]:py-1 [&_td:not(:first-child)]:text-right [&_th]:py-1 [&_th:not(:first-child)]:text-right">
      <thead><tr><th>Courier</th><th>Inside Dhaka</th><th>Outside Dhaka</th></tr></thead>
      <tbody>{couriers.map((c) => <tr key={c.id}><td>{c.name}</td><td>{taka(c.insideDhaka)}</td><td>{taka(c.outsideDhaka)}</td></tr>)}</tbody>
    </table>
  )
}
