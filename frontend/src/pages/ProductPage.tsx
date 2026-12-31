import { useQuery } from '@tanstack/react-query'
import { Rotate3d, Ruler, Truck } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { Choices } from '../components/Choices'
import { CourierCharges } from '../components/CourierCharges'
import { Price, ProductImage } from '../components/ProductCard'
import { ProductGrid } from '../components/ProductGrid'
import { ZoomImage } from '../components/ZoomImage'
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
          <Gallery key={'g' + p.id} images={p.images} spin={p.spinImages} name={p.name} />
          <div className="space-y-6">
            <div className="space-y-2">
              <PageTitle>{p.name}</PageTitle>
              <a href="#reviews" className="inline-block hover:underline">{p.reviews > 0 ? <Stars rating={p.rating} reviews={p.reviews} /> : <span className="text-sm text-stone-600">No reviews yet</span>}</a>
              <Price product={{ ...p, byYard: p.type === 'FABRIC' }} large />
            </div>
            <BuyBox key={p.id} product={p} />
            <DeliveryNote fabric={p.type === 'FABRIC'} />
          </div>
        </div>
      </div>
      <section className="rounded-xl border border-stone-200 bg-stone-50 p-6">
        <h2 className="mb-3 text-xl font-bold">Description</h2>
        <p className="max-w-prose whitespace-pre-line">{p.description}</p>
      </section>
      <ReviewSection productId={p.id} />
      {!!related.data?.length && <section><h2 className="mb-5 text-2xl font-bold">You may also like</h2><ProductGrid label="You may also like" products={related.data} /></section>}
    </div>
  )
}

function Gallery({ images, spin, name }: { images: string[]; spin: string[]; name: string }) {
  const [shown, setShown] = useState<number | 'spin'>(0)
  const all = images.length ? images : ['/images/no-image.svg']
  const spinning = shown === 'spin'
  const thumb = (on: boolean) => cx('relative rounded-lg border-2', on ? 'border-brand-600' : 'border-transparent hover:border-stone-300')
  return (
    <div className="space-y-3 md:max-w-lg">
      <div className="relative">
        <ZoomImage key={shown} images={spinning ? spin : [all[shown] ?? all[0]]} alt={name} />
        {spin.length > 0 && !spinning && (
          <button type="button" onClick={() => setShown('spin')} className="absolute top-2 right-2 flex min-h-11 items-center gap-2 rounded-lg bg-brand-700 px-4 font-semibold text-white shadow-md hover:bg-brand-800">
            <Rotate3d className="size-5" aria-hidden />See it in 360°
          </button>
        )}
      </div>
      {spinning && <p className="text-sm text-stone-600">Drag left or right to turn it. Zoom in to see it from close by; you can still turn it.</p>}
      {all.length + spin.length > 1 && (
        <div className="grid grid-cols-5 gap-2">
          {all.map((url, i) => (
            <button key={url} type="button" onClick={() => setShown(i)} aria-label={`Picture ${i + 1}`} aria-pressed={i === shown} className={thumb(i === shown)}><ProductImage src={url} alt="" /></button>
          ))}
          {spin.length > 0 && (
            <button type="button" onClick={() => setShown('spin')} aria-label="360° view" aria-pressed={spinning} className={thumb(spinning)}>
              <ProductImage src={spin[0]} alt="" />
              <span aria-hidden className="absolute inset-0 grid place-items-center"><span className="rounded-md bg-white/90 px-2 py-1 text-sm font-bold text-brand-700">360°</span></span>
            </button>
          )}
        </div>
      )}
    </div>
  )
}

function DeliveryNote({ fabric }: { fabric: boolean }) {
  const { data } = useCatalog()
  if (!data) return null
  if (fabric && data.couriers.length > 0) return (
    <Notice>
      <p className="flex items-center gap-3 font-semibold"><Truck className="size-5 shrink-0" aria-hidden />You choose the courier at checkout</p>
      <CourierCharges couriers={data.couriers} />
    </Notice>
  )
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
  const length = product.lengths.length ? (chosenLength ?? firstLength(product)) : null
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
          <OneGarment product={product} onChoose={(l) => { setLength(l); setQuantity(1) }} />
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

type Garment = 'Panjabi' | 'Formal shirt'
/** Gaj of cloth that a tailor needs for one piece in each size, for cloth of normal width. */
const NEEDED: Record<Garment, Record<string, number>> = {
  Panjabi: { 'S (38)': 2.5, 'M (40)': 2.5, 'L (42)': 3, 'XL (44)': 3, 'XXL (46)': 3.5 },
  'Formal shirt': { 'S (38)': 2, 'M (40)': 2, 'L (42)': 2.25, 'XL (44)': 2.5, 'XXL (46)': 2.5 },
}
/** The shortest length on offer that is long enough, or undefined. */
const fitting = (lengths: number[], needed: number) => lengths.filter((l) => l >= needed).sort((a, b) => a - b)[0] as number | undefined
const garmentFor = (p: Product): Garment => (/shirt/i.test(p.subcategoryName ?? '') ? 'Formal shirt' : 'Panjabi')
const firstLength = (p: Product) => fitting(p.lengths, NEEDED[garmentFor(p)]['S (38)']) ?? p.lengths[0]

/** One person buys the cloth for one panjabi or one shirt: the body size gives the length. */
function OneGarment({ product, onChoose }: { product: Product; onChoose: (length: number) => void }) {
  const [garment, setGarment] = useState<Garment>(() => garmentFor(product))
  const [size, setSize] = useState<string | null>(null)
  const needed = NEEDED[garment]
  const lengthOf = (s: string) => fitting(product.lengths, needed[s])

  function choose(newGarment: Garment, newSize: string | null) {
    const length = newSize && fitting(product.lengths, NEEDED[newGarment][newSize])
    setGarment(newGarment)
    setSize(length ? newSize : null)
    const wanted = length || fitting(product.lengths, NEEDED[newGarment]['S (38)'])
    if (wanted) onChoose(wanted)
  }
  return (
    <div className="space-y-4 rounded-xl border border-brand-100 bg-brand-50 p-4 [&_button]:bg-white">
      <div>
        <h2 className="flex items-center gap-2 font-bold"><Ruler className="size-5 text-brand-700" aria-hidden />Cloth for one person</h2>
        <p className="mt-1 text-sm text-stone-700">Tell us what you want to make and your size. We choose the length.</p>
      </div>
      <Choices label="What to make" value={garment} onChange={(g) => choose(g, size)} options={(Object.keys(NEEDED) as Garment[]).map((g) => ({ value: g, label: `One ${g.toLowerCase()}` }))} />
      <Choices label="Body size" value={size} onChange={(s) => choose(garment, s)} options={Object.keys(needed).map((s) => ({ value: s, label: s, disabled: !lengthOf(s) }))} />
      {size && <p className="font-medium text-brand-900" role="status">One {garment.toLowerCase()} in {size} needs {needed[size]} gaj. We chose {lengthOf(size)} gaj.</p>}
    </div>
  )
}
