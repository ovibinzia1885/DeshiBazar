import { ChevronLeft, ChevronRight, Pause, Play } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import type { ProductCard } from '../lib/types'
import { Price, ProductImage } from './ProductCard'
import { ButtonLink } from './ui'

/** Shows the featured panjabi products. Tick "featured" in the admin panel to add one. */
export function HeroSlider({ slides }: { slides: ProductCard[] }) {
  const track = useRef<HTMLUListElement>(null)
  const [playing, setPlaying] = useState(() => !matchMedia('(prefers-reduced-motion: reduce)').matches)
  const [held, setHeld] = useState(false)

  function move(direction: 1 | -1) {
    const list = track.current
    const slide = list?.firstElementChild
    if (!list || !slide) return
    const last = list.scrollWidth - list.clientWidth
    const atEnd = direction === 1 ? list.scrollLeft >= last - 8 : list.scrollLeft <= 8
    const step = slide.getBoundingClientRect().width + 16
    list.scrollTo({ left: atEnd ? (direction === 1 ? 0 : last) : list.scrollLeft + direction * step, behavior: 'smooth' })
  }

  useEffect(() => {
    if (!playing || held) return
    const timer = setInterval(() => !document.hidden && move(1), 4500)
    return () => clearInterval(timer)
  }, [playing, held])

  const control = 'grid size-11 place-items-center rounded-lg border border-white/40 hover:bg-white/15'
  return (
    <section aria-label="Featured panjabi" className="grid grid-cols-1 items-center gap-8 overflow-hidden rounded-2xl bg-brand-900 p-6 text-white sm:p-10 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]">
      <div>
        <h1 className="text-4xl leading-tight font-bold text-white sm:text-5xl">Panjabi for every occasion</h1>
        <p className="mt-4 max-w-md text-lg text-brand-100">Eid, holud, wedding, office or madrasa. Pick your size and colour, and we deliver it to your door.</p>
        <div className="mt-6 flex flex-wrap gap-3">
          <ButtonLink look="accent" to="/products?category=panjabi">See all panjabi</ButtonLink>
          <Link to="/advisor" className="inline-flex min-h-11 items-center rounded-lg border border-white/40 px-5 font-semibold hover:bg-white/15">Help me choose</Link>
        </div>
        {slides.length > 1 && (
          <div className="mt-8 flex gap-2">
            <button type="button" aria-label="Previous panjabi" onClick={() => move(-1)} className={control}><ChevronLeft className="size-5" aria-hidden /></button>
            <button type="button" aria-label="Next panjabi" onClick={() => move(1)} className={control}><ChevronRight className="size-5" aria-hidden /></button>
            <button type="button" aria-label={playing ? 'Stop the slider' : 'Start the slider'} onClick={() => setPlaying(!playing)} className={control}>
              {playing ? <Pause className="size-5" aria-hidden /> : <Play className="size-5" aria-hidden />}
            </button>
          </div>
        )}
      </div>
      <ul ref={track} onMouseEnter={() => setHeld(true)} onMouseLeave={() => setHeld(false)} onFocus={() => setHeld(true)} onBlur={() => setHeld(false)}
        className="-mr-6 flex snap-x snap-mandatory gap-4 relative overflow-x-auto pr-6 [scrollbar-width:none] sm:-mr-10 sm:pr-10">
        {slides.map((p, i) => (
          <li key={p.id} className="w-[70%] shrink-0 snap-start sm:w-[42%]">
            <Link to={`/product/${p.id}`} className="block rounded-xl bg-white p-3 text-stone-900 -outline-offset-4">
              <ProductImage src={p.image} alt="" eager={i < 3} />
              <p className="mt-3 truncate font-semibold">{p.name}</p>
              <Price product={p} />
            </Link>
          </li>
        ))}
      </ul>
    </section>
  )
}
