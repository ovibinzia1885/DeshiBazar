import { Link } from 'react-router'
import { discountPercent, taka } from '../lib/format'
import type { ProductCard as Product } from '../lib/types'
import { Badge, Stars } from './ui'

/** The frame of every product picture: 4 wide, 5 high. Uploaded photos already have this shape. */
export function ProductImage({ src, alt, eager }: { src: string; alt: string; eager?: boolean }) {
  return <img src={src} alt={alt} width={800} height={1000} loading={eager ? 'eager' : 'lazy'} className="aspect-4/5 w-full rounded-lg bg-stone-100 object-cover" />
}

export function Price({ product, large }: { product: Pick<Product, 'price' | 'discountPrice' | 'effectivePrice'> & { byYard: boolean }; large?: boolean }) {
  return (
    <p className="flex flex-wrap items-baseline gap-x-2">
      <span className={large ? 'text-3xl font-bold text-brand-700' : 'text-lg font-bold text-brand-700'}>{taka(product.effectivePrice)}</span>
      {product.byYard && <span className="text-sm text-stone-600">per gaj</span>}
      {product.discountPrice !== null && <s className="text-stone-500"><span className="sr-only">Before </span>{taka(product.price)}</s>}
    </p>
  )
}

export function ProductCard({ product: p, eager }: { product: Product; eager?: boolean }) {
  const discount = discountPercent(p)
  return (
    <article className="group relative flex flex-col">
      <div className="relative">
        <ProductImage src={p.image} alt="" eager={eager} />
        <div className="absolute top-2 left-2 flex flex-col items-start gap-1">
          {!p.inStock && <Badge>Out of stock</Badge>}
          {discount > 0 && <Badge tone="amber">{discount}% off</Badge>}
        </div>
      </div>
      <p className="mt-3 text-sm text-stone-500">{p.subcategoryName ?? p.categoryName}</p>
      <h3 className="leading-snug font-semibold group-hover:text-brand-700">
        <Link to={`/product/${p.id}`} className="after:absolute after:inset-0">{p.name}</Link>
      </h3>
      {p.reviews > 0 && <Stars rating={p.rating} reviews={p.reviews} />}
      <div className="mt-auto pt-1"><Price product={p} /></div>
    </article>
  )
}

export function ProductGrid({ products }: { products: Product[] }) {
  return <div className="grid grid-cols-2 gap-x-4 gap-y-8 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5">{products.map((p, i) => <ProductCard key={p.id} product={p} eager={i < 5} />)}</div>
}
