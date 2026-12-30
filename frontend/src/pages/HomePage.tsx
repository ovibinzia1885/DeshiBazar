import { useQuery } from '@tanstack/react-query'
import { useEffect } from 'react'
import { Link } from 'react-router'
import { HeroSlider } from '../components/HeroSlider'
import { ProductGrid } from '../components/ProductCard'
import { ButtonLink, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { useCatalog } from '../lib/queries'
import type { Home } from '../lib/types'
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

      <section>
        <div className="mb-5 flex items-center justify-between gap-4">
          <h2 className="text-2xl font-bold">Featured products</h2>
          <ButtonLink look="quiet" to="/products">See all</ButtonLink>
        </div>
        <ProductGrid products={home.data.featured} />
      </section>

      <AdvisorBox />
    </div>
  )
}
