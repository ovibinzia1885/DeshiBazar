import { ScrollArea } from '@base-ui/react/scroll-area'
import type { ReactNode, Ref } from 'react'
import type { ProductCard as Product } from '../lib/types'
import { ProductCard } from './ProductCard'
import { cx } from './ui'

/** A list that moves sideways. Its scroll bar is always visible, also on phones and on a Mac. */
export function ScrollRow({ label, listRef, dark, children }: { label: string; listRef?: Ref<HTMLDivElement>; dark?: boolean; children: ReactNode }) {
  return (
    <ScrollArea.Root className="relative min-w-0 pb-6">
      <ScrollArea.Viewport ref={listRef} render={<ul />} aria-label={label} className="relative flex snap-x snap-mandatory gap-4">
        {children}
      </ScrollArea.Viewport>
      <ScrollArea.Scrollbar orientation="horizontal" className={cx('flex h-3 rounded-full', dark ? 'bg-white/20' : 'bg-stone-200')}>
        <ScrollArea.Thumb className={cx('h-full rounded-full', dark ? 'bg-holud-400 hover:bg-holud-500' : 'bg-brand-600 hover:bg-brand-700')} />
      </ScrollArea.Scrollbar>
    </ScrollArea.Root>
  )
}

/** Shows 2 whole products on a phone and up to 5 on a large screen. A row of 4 or 5 products shows one less
    than it has, so that it can always be scrolled. */
export function ProductRow({ label, products }: { label: string; products: Product[] }) {
  const wide = products.length <= 4 ? '' : products.length === 5 ? 'lg:w-[calc((100%-3rem)/4)]' : 'lg:w-[calc((100%-3rem)/4)] xl:w-[calc((100%-4rem)/5)]'
  return (
    <ScrollRow label={label}>
      {products.map((p) => (
        <li key={p.id} className={cx('grid w-[calc((100%-1rem)/2)] shrink-0 snap-start md:w-[calc((100%-2rem)/3)]', wide)}>
          <ProductCard product={p} />
        </li>
      ))}
    </ScrollRow>
  )
}
