import { keepPreviousData, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { Link, useSearchParams } from 'react-router'
import { ProductImage } from '../components/ProductCard'
import { Badge, Button, ButtonLink, ConfirmButton, Empty, Pager, PageTitle, Select, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { taka } from '../lib/format'
import { useCatalog } from '../lib/queries'
import type { Page, ProductCard } from '../lib/types'
import { Table } from './Table'

export function AdminProductsPage() {
  const client = useQueryClient()
  const [params, setParams] = useSearchParams()
  const categories = useCatalog().data?.categories ?? []
  const query = params.toString()
  const products = useQuery({ queryKey: ['admin', 'products', query], queryFn: () => api<Page<ProductCard>>('/products?' + query), placeholderData: keepPreviousData })
  const change = (values: Record<string, string>) => {
    const next = new URLSearchParams(params)
    Object.entries(values).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)))
    setParams(next)
  }
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <PageTitle>Products</PageTitle>
        <ButtonLink to="/admin/products/new"><Plus className="size-5" aria-hidden />Add product</ButtonLink>
      </div>
      <div className="flex flex-wrap gap-3">
        <form className="flex w-full gap-2 sm:w-auto" onSubmit={(e) => { e.preventDefault(); change({ q: String(new FormData(e.currentTarget).get('q')).trim(), page: '' }) }}>
          <input name="q" type="search" aria-label="Search products" placeholder="Search" defaultValue={params.get('q') ?? ''} className="min-h-11 min-w-0 flex-1 rounded-lg border border-stone-300 bg-white px-3 focus:outline-2 focus:outline-brand-600" />
          <Button type="submit" look="outline">Search</Button>
        </form>
        <Select hideLabel label="Category" className="w-44" value={params.get('category') ?? 'all'} onChange={(v) => change({ category: v === 'all' ? '' : v, page: '' })}
          options={[{ value: 'all', label: 'All categories' }, ...categories.map((c) => ({ value: c.slug, label: c.name }))]} />
      </div>
      {!products.data ? <Waiting query={products} /> : products.data.total === 0 ? <Empty title="No products found" /> : (
        <Table head={['Picture', 'Name', 'Type', 'Price', 'Stock', 'Change']}>
          {products.data.items.map((p) => (
            <tr key={p.id}>
              <td><div className="w-14"><ProductImage src={p.image} alt="" /></div></td>
              <td className="min-w-48"><Link to={`/admin/products/${p.id}`} className="font-semibold hover:underline">{p.name}</Link></td>
              <td>{p.categoryName}<span className="block text-sm text-stone-600">{p.subcategoryName ?? 'No type'}</span></td>
              <td className="whitespace-nowrap">{taka(p.effectivePrice)}{p.discountPrice !== null && <s className="ml-2 text-sm text-stone-500">{taka(p.price)}</s>}</td>
              <td className="whitespace-nowrap">{p.inStock ? `${p.stock}${p.byYard ? ' gaj' : ''}` : <Badge tone="red">Out of stock</Badge>}</td>
              <td>
                <div className="flex gap-2">
                  <ButtonLink small look="outline" to={`/admin/products/${p.id}`}>Edit</ButtonLink>
                  <ConfirmButton small look="quiet" title={`Delete "${p.name}"?`} text="It disappears from the shop and from all carts, with its reviews. Old orders stay as they are." action="Delete" onConfirm={async () => {
                    await api(`/admin/products/${p.id}`, 'DELETE')
                    await client.invalidateQueries()
                  }}>Delete</ConfirmButton>
                </div>
              </td>
            </tr>
          ))}
        </Table>
      )}
      <Pager page={products.data?.page ?? 0} pages={products.data?.pages ?? 0} onChange={(p) => change({ page: p ? String(p) : '' })} />
    </>
  )
}
