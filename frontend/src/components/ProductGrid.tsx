import type { ProductCard as Product } from '../lib/types'
import { ProductCard } from './ProductCard'

/** Every list of products in the shop. A full page has 8 products: two lines of 4 on a laptop. */
export function ProductGrid({ label, products }: { label: string; products: Product[] }) {
  return (
    <ul aria-label={label} className="grid grid-cols-2 gap-x-4 gap-y-8 lg:grid-cols-4">
      {products.map((p) => <li key={p.id} className="grid"><ProductCard product={p} /></li>)}
    </ul>
  )
}
