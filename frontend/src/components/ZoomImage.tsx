import { ChevronLeft, ChevronRight, Hand, Pause, Play, RotateCcw, ZoomIn, ZoomOut } from 'lucide-react'
import { useEffect, useRef, useState, type PointerEvent } from 'react'
import { ProductImage } from './ProductCard'
import { cx } from './ui'

const MAX = 3
const STEP = 0.5
const START = { scale: 1, x: 0, y: 0 }
type View = typeof START
type Point = { x: number; y: number }

/**
 * A picture with buttons to zoom in and out; two fingers and a double click zoom too.
 * One picture: drag to move it when it is bigger. Pictures taken around a product: drag left and right to turn it, also when it is bigger.
 */
export function ZoomImage({ images, alt }: { images: string[]; alt: string }) {
  const [view, setView] = useState(START)
  /** Which picture of the turn is shown; the part after the point keeps slow drags exact. */
  const [turn, setTurn] = useState(0)
  const [moving, setMoving] = useState(false)
  const spins = images.length > 1
  const [playing, setPlaying] = useState(() => spins && !matchMedia('(prefers-reduced-motion: reduce)').matches)
  const loaded = useLoaded(images)
  const ready = loaded === images.length
  const frame = useRef<HTMLDivElement>(null)
  const pointers = useRef(new Map<number, Point>())
  const zoomed = view.scale > 1
  const turning = spins && !(moving && zoomed)

  useEffect(() => {
    if (!playing || !ready) return
    const timer = setInterval(() => setTurn((t) => Math.floor(t) + 1), 4500 / images.length)
    return () => clearInterval(timer)
  }, [playing, ready, images.length])

  /** Keeps the scale in its limits and the picture over the whole frame. */
  function fit({ scale, x, y }: View): View {
    const box = frame.current!
    const s = Math.min(MAX, Math.max(1, scale))
    const [right, down] = [(box.clientWidth * (s - 1)) / 2, (box.clientHeight * (s - 1)) / 2]
    return { scale: s, x: Math.min(right, Math.max(-right, x)), y: Math.min(down, Math.max(-down, y)) }
  }
  const zoom = (to: (scale: number) => number) => setView((v) => {
    const scale = Math.min(MAX, Math.max(1, to(v.scale)))
    return fit({ scale, x: (v.x * scale) / v.scale, y: (v.y * scale) / v.scale })
  })
  function step(by: number) {
    setPlaying(false)
    setTurn((t) => Math.floor(t) + by)
  }

  function down(e: PointerEvent) {
    setPlaying(false)
    pointers.current.set(e.pointerId, { x: e.clientX, y: e.clientY })
    if (zoomed || turning || pointers.current.size > 1) frame.current!.setPointerCapture(e.pointerId)
  }
  function move(e: PointerEvent) {
    const before = pointers.current.get(e.pointerId)
    if (!before) return
    const now = { x: e.clientX, y: e.clientY }
    const other = [...pointers.current].find(([id]) => id !== e.pointerId)?.[1]
    pointers.current.set(e.pointerId, now)
    if (other) {
      const distance = (p: Point) => Math.max(1, Math.hypot(p.x - other.x, p.y - other.y))
      zoom((scale) => (scale * distance(now)) / distance(before))
      return
    }
    // A drag over the whole width is one full turn.
    if (turning) setTurn((t) => t + ((now.x - before.x) / frame.current!.clientWidth) * images.length)
    setView((v) => fit({ ...v, x: turning ? v.x : v.x + now.x - before.x, y: v.y + now.y - before.y }))
  }
  const up = (e: PointerEvent) => pointers.current.delete(e.pointerId)

  const shown = ((Math.floor(turn) % images.length) + images.length) % images.length
  const bar = 'absolute flex items-center rounded-lg bg-white/95 shadow-md'
  const button = 'grid size-11 place-items-center rounded-lg hover:bg-brand-50 disabled:opacity-40'
  return (
    <div className="relative">
      <div ref={frame} onPointerDown={down} onPointerMove={move} onPointerUp={up} onPointerCancel={up} onPointerLeave={up}
        onDoubleClick={() => (zoomed ? setView(START) : zoom(() => 2))}
        className={cx('overflow-hidden rounded-lg select-none', zoomed ? 'touch-none' : 'touch-pan-y', zoomed || spins ? 'cursor-grab active:cursor-grabbing' : 'cursor-zoom-in')}>
        <div className="pointer-events-none" style={{ transform: `translate(${view.x}px, ${view.y}px) scale(${view.scale})` }}><ProductImage src={images[ready ? shown : 0]} alt={alt} eager /></div>
      </div>
      {spins && !ready && <p role="status" className={cx(bar, 'top-2 left-2 px-3 py-2 text-sm font-semibold')}>Loading {Math.round((loaded / images.length) * 100)}%</p>}
      {spins && zoomed && (
        <button type="button" aria-pressed={moving} onClick={() => setMoving(!moving)} className={cx(bar, 'top-2 right-2 min-h-11 gap-2 px-3 text-sm font-semibold', moving && 'text-brand-700 outline-2 outline-brand-600')}>
          <Hand className="size-5" aria-hidden />Move picture
        </button>
      )}
      {spins && (
        <div role="group" aria-label="Turn" className={cx(bar, 'bottom-2 left-2')}>
          <button type="button" aria-label="Turn left" title="Turn left" disabled={!ready} onClick={() => step(-1)} className={button}><ChevronLeft className="size-5" aria-hidden /></button>
          <button type="button" aria-label={playing ? 'Stop turning' : 'Turn by itself'} title={playing ? 'Stop turning' : 'Turn by itself'} disabled={!ready} onClick={() => setPlaying(!playing)} className={button}>
            {playing ? <Pause className="size-5" aria-hidden /> : <Play className="size-5" aria-hidden />}
          </button>
          <button type="button" aria-label="Turn right" title="Turn right" disabled={!ready} onClick={() => step(1)} className={button}><ChevronRight className="size-5" aria-hidden /></button>
        </div>
      )}
      <div role="group" aria-label="Zoom" className={cx(bar, 'right-2 bottom-2')}>
        <button type="button" aria-label="Zoom out" title="Zoom out" disabled={!zoomed} onClick={() => zoom((s) => s - STEP)} className={button}><ZoomOut className="size-5" aria-hidden /></button>
        <span role="status" className="w-12 text-center text-sm font-semibold tabular-nums">{Math.round(view.scale * 100)}%</span>
        <button type="button" aria-label="Zoom in" title="Zoom in" disabled={view.scale >= MAX} onClick={() => zoom((s) => s + STEP)} className={button}><ZoomIn className="size-5" aria-hidden /></button>
        <button type="button" aria-label="Normal size" title="Normal size" disabled={!zoomed} onClick={() => setView(START)} className={button}><RotateCcw className="size-5" aria-hidden /></button>
      </div>
    </div>
  )
}

/** Loads all pictures of a turn and keeps them, so that turning never waits for the network. Returns how many are there. */
function useLoaded(images: string[]) {
  const [count, setCount] = useState(images.length > 1 ? 0 : 1)
  const kept = useRef<HTMLImageElement[]>([])
  const list = images.join('\n')
  useEffect(() => {
    const urls = list.split('\n')
    if (urls.length < 2) return
    let current = true
    setCount(0)
    kept.current = urls.map((url) => {
      const image = new Image()
      // A picture that fails must not stop the others.
      image.onload = image.onerror = () => { if (current) setCount((n) => n + 1) }
      image.src = url
      return image
    })
    return () => { current = false }
  }, [list])
  return count
}
