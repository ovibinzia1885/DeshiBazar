import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router'
import { ProductGrid } from '../components/ProductCard'
import { ProductRow } from '../components/ScrollRow'
import { Button, Empty, ListPager, PageTitle, Select, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { useCatalog } from '../lib/queries'
import type { Page, ProductCard } from '../lib/types'

const SORTS = [
  { value: 'new', label: 'Newest first' }, { value: 'price_asc', label: 'Price: low to high' },
  { value: 'price_desc', label: 'Price: high to low' }, { value: 'name', label: 'Name' },
]
const SIZES = ['6', '20', '50', '100'].map((n) => ({ value: n, label: `${n} per page` }))
const ALL = 'all'

/** One category is a row that moves sideways, 6 products per page. All products and search results are a grid, 20 per page.
    All filters are in the address, so a page can be shared and the back button works. */
export function ProductsPage() {
  const [params, setParams] = useSearchParams()
  const categories = useCatalog().data?.categories ?? []
  const oneCategory = params.has('category')
  const defaultSize = oneCategory ? '6' : '20'
  const size = params.get('size') ?? defaultSize
  const query = new URLSearchParams([...[...params].filter(([key]) => key !== 'size'), ['size', size]]).toString()
  const products = useQuery({ queryKey: ['products', query], queryFn: () => api<Page<ProductCard>>('/products?' + query), placeholderData: keepPreviousData })

  const category = categories.find((c) => c.slug === params.get('category'))
  const type = category?.subcategories.find((s) => String(s.id) === params.get('type'))
  const search = params.get('q')
  const title = search ? `Results for "${search}"` : type ? `${category?.name}: ${type.name}` : (category?.name ?? 'All products')

  function change(values: Record<string, string>) {
    const next = new URLSearchParams(params)
    next.delete('page')
    for (const [key, value] of Object.entries(values)) {
      if (value && value !== ALL) next.set(key, value)
      else next.delete(key)
    }
    setParams(next)
  }

  const box = 'min-h-11 w-24 min-w-0 max-sm:flex-1 rounded-lg border border-stone-300 px-3 focus:outline-2 focus:outline-brand-600'
  return (
    <div className="space-y-6">
      <div>
        <PageTitle>{title}</PageTitle>
        <p className="mt-1 text-stone-600" aria-live="polite">{products.data && `${products.data.total} product${products.data.total === 1 ? '' : 's'}`}</p>
      </div>
      <div className="flex flex-wrap items-center gap-3 border-y border-stone-200 py-4 *:max-sm:w-full">
        <Select hideLabel label="Category" className="sm:w-44" value={category?.slug ?? ALL} onChange={(v) => change({ category: v, type: '', size: '' })}
          options={[{ value: ALL, label: 'All products' }, ...categories.map((c) => ({ value: c.slug, label: c.name }))]} />
        {category && (
          <Select hideLabel label="Type" className="sm:w-48" value={type ? String(type.id) : ALL} onChange={(v) => change({ type: v })}
            options={[{ value: ALL, label: 'All types' }, ...category.subcategories.map((s) => ({ value: String(s.id), label: `${s.name} (${s.products})` }))]} />
        )}
        <form key={`${params.get('min')}-${params.get('max')}`} className="flex items-center gap-2" onSubmit={(e) => {
          e.preventDefault()
          const data = new FormData(e.currentTarget)
          change({ min: String(data.get('min')), max: String(data.get('max')) })
        }}>
          <input name="min" type="number" min={0} inputMode="numeric" placeholder="Min ৳" aria-label="Lowest price" defaultValue={params.get('min') ?? ''} className={box} />
          <span aria-hidden>–</span>
          <input name="max" type="number" min={0} inputMode="numeric" placeholder="Max ৳" aria-label="Highest price" defaultValue={params.get('max') ?? ''} className={box} />
          <Button type="submit" look="outline">Set price</Button>
        </form>
        <Select hideLabel label="Sort by" className="sm:ml-auto sm:w-48" value={params.get('sort') ?? 'new'} onChange={(v) => change({ sort: v === 'new' ? '' : v })} options={SORTS} />
      </div>
      {!products.data ? <Waiting query={products} /> : products.data.items.length === 0 ? (
        <Empty title="No products found" text="Try another word, type or price."><Button onClick={() => setParams({})}>Show all products</Button></Empty>
      ) : (
        <div className={products.isPlaceholderData ? 'opacity-50' : ''}>
          {oneCategory ? <ProductRow key={products.data.items[0].id} label={title} products={products.data.items} /> : <ProductGrid products={products.data.items} />}
        </div>
      )}
      {products.data && (
        <ListPager list={products.data} onChange={(p) => {
          const next = new URLSearchParams(params)
          if (p) next.set('page', String(p))
          else next.delete('page')
          setParams(next)
        }}>
          <Select hideLabel label="Products per page" className="w-40" value={size} onChange={(v) => change({ size: v === defaultSize ? '' : v })} options={oneCategory ? SIZES : SIZES.slice(1)} />
        </ListPager>
      )}
    </div>
  )
}
