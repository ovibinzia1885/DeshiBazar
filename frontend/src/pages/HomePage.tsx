import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import { HeroSlider } from '../components/HeroSlider'
import { ProductGrid } from '../components/ProductCard'
import { ProductRow } from '../components/ScrollRow'
import { ButtonLink, ListPager, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { useCatalog } from '../lib/queries'
import type { Category, Home, Page, ProductCard } from '../lib/types'
import { AdvisorBox } from './AdvisorPage'

export function HomePage() {
  const home = useQuery({ queryKey: ['home'], queryFn: () => api<Home>('/home') })
  const { data: catalog } = useCatalog()
  useEffect(() => {
    document.title = 'DeshiBazar | Panjabi, than kapor, wallets, belts and bags'
  }, [])
  if (!home.data) return <Waiting query={home} />
  return (
    <div className="space-y-14">
      <HeroSlider slides={home.data.slides} />

      <section>
        <h2 className="mb-5 text-2xl font-bold">Shop by category</h2>
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-5">
          {catalog?.categories.map((c) => (
            <Link key={c.id} to={`/products?category=${c.slug}`} className="group flex items-center gap-4 rounded-xl border border-stone-200 p-3 hover:border-brand-600">
              <img src={c.image} alt="" width={160} height={200} className="aspect-4/5 w-16 rounded-lg object-cover sm:w-20" />
              <span className="font-bold group-hover:text-brand-700 sm:text-lg">{c.name}</span>
            </Link>
          ))}
        </div>
      </section>

      {catalog?.categories.map((c) => <CategoryRow key={c.id} category={c} />)}

      <AdvisorBox />

      <AllProducts />
    </div>
  )
}

/** The newest products of one category. "See all" has the rest. */
function CategoryRow({ category: c }: { category: Category }) {
  const { data } = useQuery({ queryKey: ['products', 'row', c.slug], queryFn: () => api<Page<ProductCard>>(`/products?category=${c.slug}`) })
  if (!data?.total) return null
  return (
    <section>
      <div className="mb-5 flex items-center justify-between gap-4">
        <h2 className="text-2xl font-bold">{c.name}</h2>
        <ButtonLink look="quiet" to={`/products?category=${c.slug}`}>See all {data.total}</ButtonLink>
      </div>
      <ProductRow label={c.name} products={data.items} />
    </section>
  )
}

function AllProducts() {
  const [page, setPage] = useState(0)
  const top = useRef<HTMLElement>(null)
  const products = useQuery({ queryKey: ['products', 'home', page], queryFn: () => api<Page<ProductCard>>(`/products?page=${page}`), placeholderData: keepPreviousData })
  return (
    <section ref={top}>
      <h2 className="mb-5 text-2xl font-bold">All products</h2>
      {!products.data ? <Waiting query={products} /> : (
        <div className="space-y-8">
          <div className={products.isPlaceholderData ? 'opacity-50' : ''}><ProductGrid products={products.data.items} /></div>
          <ListPager list={products.data} onChange={(p) => { setPage(p); top.current?.scrollIntoView() }} />
        </div>
      )}
    </section>
  )
}
