import { useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, ArrowRight, ImagePlus, Plus, Trash2 } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { Badge, Button, Card, cx, FormMessage, Input, notify, PageTitle, Select, Textarea, useSubmit, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { paint } from '../lib/colours'
import { useCatalog } from '../lib/queries'
import type { Category, Product, ProductType } from '../lib/types'
import { ZoomImage } from '../components/ZoomImage'
import { isPlaceholder, readPhoto, type Photo } from './photos'

const MAX_PHOTOS = 8
const MIN_SPIN = 8
const MAX_SPIN = 36
const SIZES: Partial<Record<ProductType, string[]>> = {
  PANJABI: ['S (38)', 'M (40)', 'L (42)', 'XL (44)', 'XXL (46)'],
  BELT: ['32', '34', '36', '38', '40', '42'],
}

export function ProductFormPage() {
  const { id } = useParams()
  const catalog = useCatalog()
  const product = useQuery({ queryKey: ['admin', 'product', id], queryFn: () => api<Product>(`/products/${id}`), enabled: !!id, staleTime: Infinity, gcTime: 0 })
  if (!catalog.data) return <Waiting query={catalog} />
  if (id && !product.data) return <Waiting query={product} />
  return <ProductForm key={id} product={id ? product.data : undefined} categories={catalog.data.categories} />
}

interface Row { key: number; colour: string; size: string; stock: string }
let nextKey = 0
const row = (colour: string, size: string, stock: string): Row => ({ key: nextKey++, colour, size, stock })

function ProductForm({ product, categories }: { product?: Product; categories: Category[] }) {
  const navigate = useNavigate()
  const client = useQueryClient()
  const form = useSubmit()
  const [categoryId, setCategoryId] = useState(String(product?.categoryId ?? categories[0].id))
  const [typeId, setTypeId] = useState(String(product?.subcategoryId ?? ''))
  const [photos, setPhotos] = useState<Photo[]>(() => (product?.images ?? []).map((url) => ({ key: url, url })))
  const [spin, setSpin] = useState<Photo[]>(() => (product?.spinImages ?? []).map((url) => ({ key: url, url })))
  const [rows, setRows] = useState<Row[]>(() => product?.variants.map((v) => row(v.colour, v.size, String(v.stock))) ?? [])
  const category = categories.find((c) => String(c.id) === categoryId)!
  const isFabric = category.type === 'FABRIC'
  const sizes = SIZES[category.type]

  function chooseCategory(id: string) {
    setCategoryId(id)
    setTypeId('')
    // Sizes of another category do not fit.
    if (categories.find((c) => String(c.id) === id)?.type !== category.type) setRows([])
  }

  return (
    <form noValidate className="space-y-6" onSubmit={form.onSubmit(async (v) => {
      const data = new FormData()
      const files = [...photos, ...spin].flatMap((p) => (p.file ? [p.file] : []))
      files.forEach((f) => data.append('files', f))
      const nameOf = (p: Photo) => (p.file ? `new:${files.indexOf(p.file)}` : p.url)
      const body = {
        name: v.name, description: v.description, categoryId: Number(categoryId), subcategoryId: typeId ? Number(typeId) : null,
        price: v.price || null, discountPrice: v.discountPrice || null, featured: v.featured === 'on',
        lengths: isFabric ? (v.lengths ?? '').split(/[,\s]+/).filter(Boolean).map((l) => (Number.isNaN(Number(l)) ? 0 : l)) : [],
        variants: rows.map((r) => ({ colour: r.colour, size: r.size, stock: r.stock || null })),
        images: photos.map(nameOf),
        spinImages: spin.map(nameOf),
      }
      data.append('product', new Blob([JSON.stringify(body)], { type: 'application/json' }))
      await api('/admin/products' + (product ? `/${product.id}` : ''), product ? 'PUT' : 'POST', data)
      await client.invalidateQueries({ predicate: (q) => !(q.queryKey[0] === 'admin' && q.queryKey[1] === 'product') })
      notify('Product saved')
      navigate('/admin/products')
    })}>
      <Link to="/admin/products" className="inline-block text-brand-700 underline">All products</Link>
      <PageTitle>{product ? 'Edit product' : 'Add product'}</PageTitle>
      <Photos photos={photos} error={form.fields.images} setPhotos={(next) => {
        setPhotos(next)
        // The rendered 360° view of a sample product does not fit real photos.
        if (next.some((p) => p.file)) setSpin(spin.filter((p) => !isPlaceholder(p)))
      }} />
      <SpinPhotos photos={spin} setPhotos={setSpin} error={form.fields.spinImages} />
      <Card title="Details">
        <div className="grid gap-4 md:grid-cols-2">
          <Input label="Name" name="name" defaultValue={product?.name} error={form.fields.name} className="md:col-span-2" />
          <Textarea label="Description" name="description" rows={6} defaultValue={product?.description} error={form.fields.description} className="md:col-span-2" />
          <Select label="Category" value={categoryId} onChange={chooseCategory} options={categories.map((c) => ({ value: String(c.id), label: c.name }))} error={form.fields.categoryId} />
          <Select label="Type" value={typeId} onChange={setTypeId} options={category.subcategories.map((s) => ({ value: String(s.id), label: s.name }))} error={form.fields.subcategoryId}
            hint={<>Missing a type? <Link to="/admin/types" className="text-brand-700 underline">Add it here</Link> first.</>} />
          <Input label={isFabric ? 'Price per gaj (৳)' : 'Price (৳)'} name="price" type="number" min={1} step="0.01" defaultValue={product?.price} error={form.fields.price} />
          <Input label="Discount price (optional)" name="discountPrice" type="number" min={1} step="0.01" defaultValue={product?.discountPrice ?? ''} error={form.fields.discountPrice} />
          {isFabric && <Input label="Lengths to choose, in gaj" name="lengths" defaultValue={product?.lengths.join(', ') || '2, 2.25, 2.5, 3, 3.5'} error={form.fields.lengths} hint="Separate them with a comma." />}
          <label className="flex min-h-11 items-center gap-3 md:col-span-2">
            <input type="checkbox" name="featured" defaultChecked={product?.featured} className="size-5 accent-brand-600" />
            Show on the home page{['PANJABI', 'WALLET', 'BAG'].includes(category.type) && ' and in the slider'}
          </label>
        </div>
      </Card>
      <Stock rows={rows} setRows={setRows} sizes={sizes} isFabric={isFabric} error={form.fields.variants} />
      <FormMessage>{form.message}</FormMessage>
      <Button type="submit" busy={form.busy}>Save product</Button>
    </form>
  )
}

function Photos({ photos, setPhotos, error }: { photos: Photo[]; setPhotos: (photos: Photo[]) => void; error?: string }) {
  const [problem, setProblem] = useState('')

  async function add(files: File[]) {
    const read = await Promise.allSettled(files.map((f) => readPhoto(f)))
    const added = read.flatMap((r) => (r.status === 'fulfilled' ? [r.value] : []))
    const kept = added.length ? photos.filter((p) => !isPlaceholder(p)) : photos
    setProblem(added.length < files.length ? 'Some files are not pictures that we can open. Use JPG or PNG.'
      : kept.length + added.length > MAX_PHOTOS ? `A product can have up to ${MAX_PHOTOS} pictures.` : '')
    setPhotos([...kept, ...added].slice(0, MAX_PHOTOS))
  }
  function move(i: number, by: number) {
    const next = [...photos]
    ;[next[i], next[i + by]] = [next[i + by], next[i]]
    setPhotos(next)
  }
  const tool = 'grid size-9 place-items-center rounded-md hover:bg-stone-100 disabled:opacity-30'
  return (
    <Card title="Pictures">
      <p className="mb-4 max-w-prose text-stone-600">Upload any photo, also straight from your phone. We turn it upright and fit it into the frame of the shop. The first picture is the main one.</p>
      <div className="grid grid-cols-2 gap-4 sm:grid-cols-4 xl:grid-cols-6">
        {photos.map((p, i) => (
          <figure key={p.key} className="relative rounded-xl border border-stone-200 p-2">
            <img src={p.url} alt={`Picture ${i + 1}`} className="aspect-4/5 w-full rounded-lg bg-stone-100 object-contain" />
            {i === 0 && <span className="absolute top-3 left-3"><Badge tone="green">Main</Badge></span>}
            <figcaption className="mt-1 flex items-center justify-between">
              <button type="button" className={tool} aria-label={`Move picture ${i + 1} left`} disabled={i === 0} onClick={() => move(i, -1)}><ArrowLeft className="size-4" aria-hidden /></button>
              <button type="button" className={tool} aria-label={`Move picture ${i + 1} right`} disabled={i === photos.length - 1} onClick={() => move(i, 1)}><ArrowRight className="size-4" aria-hidden /></button>
              <button type="button" className={tool} aria-label={`Remove picture ${i + 1}`} onClick={() => setPhotos(photos.filter((x) => x !== p))}><Trash2 className="size-4" aria-hidden /></button>
            </figcaption>
          </figure>
        ))}
        <PictureDrop onFiles={add}>Upload pictures</PictureDrop>
      </div>
      {(problem || error) && <p role="alert" className="mt-3 font-medium text-red-700">{problem || error}</p>}
    </Card>
  )
}

/** The pictures around a product. They are chosen all at once, because their order makes the turn. */
function SpinPhotos({ photos, setPhotos, error }: { photos: Photo[]; setPhotos: (photos: Photo[]) => void; error?: string }) {
  const [problem, setProblem] = useState('')
  const [reading, setReading] = useState(false)

  async function choose(files: File[]) {
    if (files.length < MIN_SPIN || files.length > MAX_SPIN) return setProblem(`Choose ${MIN_SPIN} to ${MAX_SPIN} pictures together. You chose ${files.length}.`)
    setProblem('')
    setReading(true)
    // Phones and cameras number their files, so the names give the order in which the photos were taken.
    const sorted = files.sort((a, b) => a.name.localeCompare(b.name, undefined, { numeric: true }))
    const read: Photo[] = []
    try {
      // One after the other: many large photos at once need too much memory.
      for (const file of sorted) read.push(await readPhoto(file, 2000))
      setPhotos(read)
    } catch {
      setProblem('Some files are not pictures that we can open. Use JPG or PNG.')
    }
    setReading(false)
  }
  return (
    <Card title="360° view (optional)">
      <p className="mb-4 max-w-prose text-stone-600">Customers can turn the product and look at it from all sides. Put the product on a turning plate and keep the phone still. Take a photo, turn the plate a little to the right, and repeat until it is back at the start: 24 photos are best, {MIN_SPIN} are enough. Then upload all of them together.</p>
      <div className="grid gap-4 sm:grid-cols-2 lg:max-w-2xl">
        <PictureDrop onFiles={choose}>{reading ? 'Reading the pictures…' : photos.length ? 'Replace all pictures' : `Upload ${MIN_SPIN} to ${MAX_SPIN} pictures`}</PictureDrop>
        {photos.length > 0 && (
          <div>
            <ZoomImage key={photos[0].key} images={photos.map((p) => p.url)} alt="360° view" />
            <div className="mt-2 flex flex-wrap items-center justify-between gap-2">
              <span className="text-stone-600">{photos.length} pictures</span>
              <Button look="outline" onClick={() => setPhotos([])}><Trash2 className="size-4" aria-hidden />Remove 360° view</Button>
            </div>
          </div>
        )}
      </div>
      {(problem || error) && <p role="alert" className="mt-3 font-medium text-red-700">{problem || error}</p>}
    </Card>
  )
}

function PictureDrop({ onFiles, children }: { onFiles: (files: File[]) => Promise<void>; children: ReactNode }) {
  const [dragging, setDragging] = useState(false)
  return (
    <label onDragOver={(e) => { e.preventDefault(); setDragging(true) }} onDragLeave={() => setDragging(false)}
      onDrop={(e) => { e.preventDefault(); setDragging(false); void onFiles([...e.dataTransfer.files]) }}
      className={cx('flex aspect-4/5 cursor-pointer flex-col items-center justify-center gap-2 rounded-xl border-2 border-dashed p-3 text-center font-semibold text-brand-700 has-focus-visible:outline-2 has-focus-visible:outline-brand-600', dragging ? 'border-brand-600 bg-brand-50' : 'border-stone-300 hover:border-brand-600')}>
      <ImagePlus className="size-8" aria-hidden />{children}
      <input type="file" accept="image/*" multiple className="sr-only" onChange={(e) => { const files = [...(e.target.files ?? [])]; e.target.value = ''; void onFiles(files) }} />
    </label>
  )
}

function Stock({ rows, setRows, sizes, isFabric, error }: { rows: Row[]; setRows: (rows: Row[]) => void; sizes?: string[]; isFabric: boolean; error?: string }) {
  const [colours, setColours] = useState('')
  const [stock, setStock] = useState('10')
  const edit = (key: number, change: Partial<Row>) => setRows(rows.map((r) => (r.key === key ? { ...r, ...change } : r)))
  const cell = 'min-h-11 w-full min-w-24 rounded-lg border border-stone-300 px-3 focus:outline-2 focus:outline-brand-600'

  /** One row for every colour and size that is not there yet. */
  function addColours() {
    const names = colours.split(',').map((c) => c.trim()).filter(Boolean)
    const added = (names.length ? names : ['']).flatMap((c) => (sizes ?? ['']).map((s) => row(c, s, stock)))
    const known = new Set(rows.map((r) => `${r.colour.toLowerCase()}|${r.size}`))
    setRows([...rows, ...added.filter((r) => !known.has(`${r.colour.toLowerCase()}|${r.size}`))])
    setColours('')
  }
  return (
    <Card title={sizes ? 'Colours, sizes and stock' : 'Colours and stock'}>
      <p className="mb-4 max-w-prose text-stone-600">The shop only shows colours that are in stock. Set the stock to 0 to hide a colour or size.{isFabric && ' Stock is in gaj.'}</p>
      <div className="mb-5 flex flex-wrap items-end gap-3 rounded-lg bg-stone-50 p-4">
        <Input label="New colours" value={colours} onChange={(e) => setColours(e.target.value)} placeholder="White, Navy Blue" className="min-w-56 flex-1" />
        <Input label={sizes ? 'Stock of each size' : 'Stock'} type="number" min={0} value={stock} onChange={(e) => setStock(e.target.value)} className="w-40" />
        <Button look="outline" onClick={addColours}><Plus className="size-5" aria-hidden />Add</Button>
      </div>
      {rows.length > 0 && (
        <div className="relative overflow-x-auto">
          <table className="w-full max-w-3xl text-left [&_td]:py-1 [&_td]:pr-3">
            <thead><tr className="text-sm text-stone-600"><th scope="col" className="pb-2">Colour</th>{sizes && <th scope="col" className="pb-2">Size</th>}<th scope="col" className="pb-2">Stock</th><th><span className="sr-only">Remove</span></th></tr></thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.key}>
                  <td><span className="flex items-center gap-2"><span aria-hidden className="size-6 shrink-0 rounded-full border border-stone-400" style={{ background: paint(r.colour) ?? 'transparent' }} /><input aria-label="Colour" value={r.colour} maxLength={40} onChange={(e) => edit(r.key, { colour: e.target.value })} className={cell} /></span></td>
                  {sizes && <td><input aria-label="Size" value={r.size} maxLength={20} onChange={(e) => edit(r.key, { size: e.target.value })} className={cell} /></td>}
                  <td><input aria-label="Stock" type="number" min={0} step={isFabric ? '0.25' : '1'} value={r.stock} onChange={(e) => edit(r.key, { stock: e.target.value })} className={cell} /></td>
                  <td><button type="button" aria-label={`Remove ${r.colour} ${r.size}`} onClick={() => setRows(rows.filter((x) => x !== r))} className="grid size-11 place-items-center rounded-lg hover:bg-red-50 hover:text-red-700"><Trash2 className="size-5" aria-hidden /></button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {error && <p role="alert" className="mt-3 font-medium text-red-700">{error}</p>}
    </Card>
  )
}
