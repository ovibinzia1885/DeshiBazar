import { useQuery } from '@tanstack/react-query'
import { Ruler, Truck } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { Choices } from '../components/Choices'
import { Price, ProductGrid, ProductImage } from '../components/ProductCard'
import { Badge, Button, cx, Notice, notify, notifyError, PageTitle, Quantity, Stars, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { paint } from '../lib/colours'
import { taka } from '../lib/format'
import { useCartChange, useCatalog } from '../lib/queries'
import type { Product, ProductCard } from '../lib/types'
import { ReviewSection } from './ReviewSection'

export function ProductPage() {
  const id = useParams().id!
  const product = useQuery({ queryKey: ['product', id], queryFn: () => api<Product>(`/products/${encodeURIComponent(id)}`) })
  const related = useQuery({ queryKey: ['related', id], queryFn: () => api<ProductCard[]>(`/products/${encodeURIComponent(id)}/related`), enabled: !!product.data })
  if (!product.data) return <Waiting query={product} />
  const p = product.data
  return (
    <div className="space-y-12">
      <div className="space-y-4">
        <nav aria-label="You are here" className="text-sm text-stone-600">
          <Link to="/products" className="hover:underline">All products</Link> / <Link to={`/products?category=${p.categorySlug}`} className="hover:underline">{p.categoryName}</Link>
          {p.subcategoryName && <> / <Link to={`/products?category=${p.categorySlug}&type=${p.subcategoryId}`} className="hover:underline">{p.subcategoryName}</Link></>}
        </nav>
        <div className="grid gap-8 md:grid-cols-2 lg:gap-14">
          <Gallery key={'g' + p.id} images={p.images} name={p.name} />
          <div className="space-y-6">
            <div className="space-y-2">
              <PageTitle>{p.name}</PageTitle>
              <a href="#reviews" className="inline-block hover:underline">{p.reviews > 0 ? <Stars rating={p.rating} reviews={p.reviews} /> : <span className="text-sm text-stone-600">No reviews yet</span>}</a>
              <Price product={{ ...p, byYard: p.type === 'FABRIC' }} large />
            </div>
            <BuyBox key={p.id} product={p} />
            <DeliveryNote />
          </div>
        </div>
      </div>
      <section className="rounded-xl border border-stone-200 bg-stone-50 p-6">
        <h2 className="mb-3 text-xl font-bold">Description</h2>
        <p className="max-w-prose whitespace-pre-line">{p.description}</p>
      </section>
      <ReviewSection productId={p.id} />
      {!!related.data?.length && <section><h2 className="mb-5 text-2xl font-bold">You may also like</h2><ProductGrid products={related.data} /></section>}
    </div>
  )
}

function Gallery({ images, name }: { images: string[]; name: string }) {
  const [shown, setShown] = useState(0)
  const all = images.length ? images : ['/images/no-image.svg']
  return (
    <div className="space-y-3 md:max-w-lg">
      <ProductImage src={all[shown] ?? all[0]} alt={name} eager />
      {all.length > 1 && (
        <div className="grid grid-cols-5 gap-2">
          {all.map((url, i) => (
            <button key={url} type="button" onClick={() => setShown(i)} aria-label={`Picture ${i + 1}`} aria-pressed={i === shown}
              className={cx('rounded-lg border-2', i === shown ? 'border-brand-600' : 'border-transparent hover:border-stone-300')}><ProductImage src={url} alt="" /></button>
          ))}
        </div>
      )}
    </div>
  )
}

function DeliveryNote() {
  const { data } = useCatalog()
  if (!data) return null
  return <Notice className="flex items-center gap-3"><Truck className="size-5 shrink-0" aria-hidden />Delivery inside Dhaka {taka(data.deliveryInsideDhaka)}, outside Dhaka {taka(data.deliveryOutsideDhaka)}</Notice>
}

function BuyBox({ product }: { product: Product }) {
  const navigate = useNavigate()
  const change = useCartChange()
  const smallest = product.lengths.length ? Math.min(...product.lengths) : 1
  const inStock = product.variants.filter((v) => v.stock >= smallest)
  const colours = [...new Set(inStock.map((v) => v.colour))].filter(Boolean)
  const [chosenColour, setColour] = useState<string | null>(null)
  const [chosenSize, setSize] = useState<string | null>(null)
  const [chosenLength, setLength] = useState<number | null>(null)
  const [quantity, setQuantity] = useState(1)

  if (inStock.length === 0) return <Notice tone="amber">This product is out of stock right now.</Notice>

  const colour = colours.length ? (chosenColour && colours.includes(chosenColour) ? chosenColour : colours[0]) : ''
  const sizes = product.variants.filter((v) => v.colour === colour && v.size)
  const size = sizes.some((v) => v.size === chosenSize && v.stock >= smallest) ? chosenSize : null
  const variant = inStock.find((v) => v.colour === colour && v.size === (size ?? ''))
  const length = product.lengths.length ? (chosenLength ?? product.lengths[0]) : null
  const max = variant ? Math.min(20, Math.floor(variant.stock / (length ?? 1))) : 20
  const amount = Math.min(quantity, Math.max(1, max))

  function add(then: () => void) {
    if (!variant) return notify('Choose a size first', true)
    change.mutate({ method: 'POST', body: { variantId: variant.id, length, quantity: amount } }, { onSuccess: then, onError: notifyError })
  }

  return (
    <div className="space-y-6">
      {colours.length > 0 && (
        <Group title="Colour" chosen={colour}>
          <Choices label="Colour" value={colour} onChange={setColour} options={colours.map((c) => ({ value: c, label: <Swatch name={c} /> }))} />
        </Group>
      )}
      {sizes.length > 0 && (
        <Group title="Size" chosen={size ?? 'Choose one'}>
          <Choices label="Size" value={size} onChange={setSize} options={sizes.map((v) => ({ value: v.size, label: v.size, disabled: v.stock < smallest }))} />
          {product.type === 'PANJABI' && <p className="mt-2 text-sm text-stone-600">The number is the chest size in inches.</p>}
        </Group>
      )}
      {length !== null && (
        <>
          <OnePanjabi lengths={product.lengths} onChoose={(l) => { setLength(l); setQuantity(1) }} />
          <Group title="Length" chosen={`${length} gaj`}>
            <Choices label="Length" value={length} onChange={setLength} options={product.lengths.map((l) => ({ value: l, label: `${l} gaj`, disabled: !!variant && variant.stock < l }))} />
          </Group>
          <p className="text-lg">Price for {length} gaj: <strong>{taka(length * product.effectivePrice)}</strong></p>
        </>
      )}
      <div className="flex flex-wrap items-center gap-4">
        <Quantity label="Quantity" value={amount} max={max} onChange={setQuantity} />
        {variant && max > 0 && max <= 5 && <Badge tone="amber">Only {max} left</Badge>}
      </div>
      <div className="grid gap-3 sm:grid-cols-2">
        <Button look="outline" busy={change.isPending} disabled={!!variant && max < 1} onClick={() => add(() => notify('Added to your cart'))}>Add to cart</Button>
        <Button busy={change.isPending} disabled={!!variant && max < 1} onClick={() => add(() => navigate('/cart'))}>Buy now</Button>
      </div>
    </div>
  )
}

function Group({ title, chosen, children }: { title: string; chosen: string; children: React.ReactNode }) {
  return <div><p className="mb-2"><strong>{title}:</strong> {chosen}</p>{children}</div>
}

function Swatch({ name }: { name: string }) {
  const colour = paint(name)
  return <span className="flex items-center gap-2">{colour && <span aria-hidden className="size-5 rounded-full border border-stone-400" style={{ background: colour }} />}{name}</span>
}

/** Gaj of cloth that a tailor needs for one panjabi of this size, for cloth of normal width. */
const NEEDED: [size: string, gaj: number][] = [['S (38)', 2.5], ['M (40)', 2.5], ['L (42)', 3], ['XL (44)', 3], ['XXL (46)', 3.5]]

/** One person buys the cloth for one panjabi: the body size gives the length. */
function OnePanjabi({ lengths, onChoose }: { lengths: number[]; onChoose: (length: number) => void }) {
  const [size, setSize] = useState<string | null>(null)
  const fitting = (needed: number) => Math.min(...lengths.filter((l) => l >= needed))
  const options = NEEDED.filter(([, needed]) => Number.isFinite(fitting(needed)))
  const chosen = options.find(([s]) => s === size)
  if (options.length === 0) return null
  return (
    <div className="rounded-xl border border-brand-100 bg-brand-50 p-4">
      <h2 className="flex items-center gap-2 font-bold"><Ruler className="size-5 text-brand-700" aria-hidden />Cloth for one panjabi</h2>
      <p className="mt-1 mb-3 text-sm text-stone-700">Choose your size, and we choose the length for one person.</p>
      <div className="[&_button]:bg-white">
        <Choices label="Panjabi size" value={size} onChange={(s) => { setSize(s); onChoose(fitting(NEEDED.find(([n]) => n === s)![1])) }} options={options.map(([s]) => ({ value: s, label: s }))} />
      </div>
      {chosen && <p className="mt-3 font-medium text-brand-900" role="status">For {chosen[0]} you need {chosen[1]} gaj. We chose {fitting(chosen[1])} gaj.</p>}
    </div>
  )
}
