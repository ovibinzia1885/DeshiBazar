import { ChevronLeft, ChevronRight, Pause, Play } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import type { ProductCard } from '../lib/types'
import { Price, ProductImage } from './ProductCard'
import { ButtonLink } from './ui'

/** Two featured products at a time: panjabi, wallets and bags. The admin panel decides which ones are featured. */
export function HeroSlider({ slides }: { slides: ProductCard[] }) {
  const track = useRef<HTMLUListElement>(null)
  const [playing, setPlaying] = useState(() => !matchMedia('(prefers-reduced-motion: reduce)').matches)
  const [held, setHeld] = useState(false)

  function move(direction: 1 | -1) {
    const list = track.current
    if (!list) return
    const last = list.scrollWidth - list.clientWidth
    const atEnd = direction === 1 ? list.scrollLeft >= last - 8 : list.scrollLeft <= 8
    // Both cards change at once; the gap between two cards is 16 pixels.
    const step = list.clientWidth + 16
    list.scrollTo({ left: atEnd ? (direction === 1 ? 0 : last) : list.scrollLeft + direction * step, behavior: 'smooth' })
  }

  useEffect(() => {
    if (!playing || held) return
    const timer = setInterval(() => !document.hidden && move(1), 4500)
    return () => clearInterval(timer)
  }, [playing, held])

  const control = 'grid size-11 place-items-center rounded-lg border border-white/40 hover:bg-white/15'
  return (
    <section aria-label="Featured products" className="grid grid-cols-1 items-center gap-8 overflow-hidden rounded-2xl bg-brand-900 p-6 text-white sm:p-10 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]">
      <div>
        <h1 className="text-4xl leading-tight font-bold text-white sm:text-5xl">Panjabi for every occasion</h1>
        <p className="mt-4 max-w-md text-lg text-brand-100">Eid, holud, wedding, office or madrasa. Pick your size and colour, and we deliver it to your door.</p>
        <div className="mt-6 flex flex-wrap gap-3">
          <ButtonLink look="accent" to="/products?category=panjabi">See all panjabi</ButtonLink>
          <Link to="/advisor" className="inline-flex min-h-11 items-center rounded-lg border border-white/40 px-5 font-semibold hover:bg-white/15">Help me choose</Link>
        </div>
        {slides.length > 2 && (
          <div className="mt-8 flex gap-2">
            <button type="button" aria-label="Previous products" onClick={() => move(-1)} className={control}><ChevronLeft className="size-5" aria-hidden /></button>
            <button type="button" aria-label="Next products" onClick={() => move(1)} className={control}><ChevronRight className="size-5" aria-hidden /></button>
            <button type="button" aria-label={playing ? 'Stop the slider' : 'Start the slider'} onClick={() => setPlaying(!playing)} className={control}>
              {playing ? <Pause className="size-5" aria-hidden /> : <Play className="size-5" aria-hidden />}
            </button>
          </div>
        )}
      </div>
      <div className="min-w-0" onPointerEnter={() => setHeld(true)} onPointerLeave={() => setHeld(false)} onFocus={() => setHeld(true)} onBlur={() => setHeld(false)}>
        <ul ref={track} aria-label="Featured products" className="relative flex snap-x snap-mandatory gap-4 overflow-x-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
        {slides.map((p, i) => (
          <li key={p.id} className="w-[calc(50%-0.5rem)] shrink-0 snap-start">
            <Link to={`/product/${p.id}`} className="block h-full rounded-xl bg-white p-2 text-stone-900 -outline-offset-4 sm:p-3">
              <ProductImage src={p.image} alt="" eager={i < 3} />
              <p className="mt-3 text-sm text-stone-500">{p.categoryName}</p>
              <p className="truncate font-semibold">{p.name}</p>
              <Price product={p} />
            </Link>
          </li>
        ))}
        </ul>
      </div>
    </section>
  )
}
