import { ScrollArea } from '@base-ui/react/scroll-area'
import type { ReactNode, Ref } from 'react'
import type { ProductCard as Product } from '../lib/types'
import { ProductCard } from './ProductCard'
import { cx } from './ui'

/** A list that moves sideways. Its scroll bar is always visible, also on phones, on a Mac and when everything fits. */
export function ScrollRow({ label, listRef, dark, className = 'flex gap-4', children }: { label: string; className?: string; listRef?: Ref<HTMLDivElement>; dark?: boolean; children: ReactNode }) {
  return (
    <ScrollArea.Root className="relative min-w-0 pb-6">
      <ScrollArea.Viewport ref={listRef} render={<ul />} aria-label={label} className={cx('relative snap-x snap-mandatory', className)}>
        {children}
      </ScrollArea.Viewport>
      <ScrollArea.Scrollbar keepMounted orientation="horizontal" className={cx('flex h-3 rounded-full [&:not([data-has-overflow-x])>*]:w-full!', dark ? 'bg-white/20' : 'bg-stone-200')}>
        <ScrollArea.Thumb className={cx('h-full rounded-full', dark ? 'bg-holud-400 hover:bg-holud-500' : 'bg-brand-600 hover:bg-brand-700')} />
      </ScrollArea.Scrollbar>
    </ScrollArea.Root>
  )
}

/** How many whole products one screen shows on a large screen. A page of 4, 5 or 6 products fits completely on a laptop,
    a longer list moves in whole screens where possible. */
function columns(count: number) {
  if (count === 6) return 'lg:auto-cols-[calc((100%-2rem)/3)] xl:auto-cols-[calc((100%-5rem)/6)]'
  if (count === 4 || count === 8) return 'lg:auto-cols-[calc((100%-3rem)/4)]'
  return 'lg:auto-cols-[calc((100%-3rem)/4)] xl:auto-cols-[calc((100%-4rem)/5)]'
}

/** Every list of products in the shop: 2 whole products on a phone, 3 on a tablet, up to 6 on a laptop, and two lines when
    there are more than 10. "fit" is the size of a full page, so that a shorter last page has cards of the same size. */
export function ProductRow({ label, products, fit = products.length }: { label: string; products: Product[]; fit?: number }) {
  return (
    <ScrollRow label={label} className={cx('grid grid-flow-col gap-x-4 gap-y-8 auto-cols-[calc((100%-1rem)/2)] md:auto-cols-[calc((100%-2rem)/3)]',
      columns(fit), products.length > 10 && 'grid-rows-2')}>
      {products.map((p) => <li key={p.id} className="grid snap-start"><ProductCard product={p} /></li>)}
    </ScrollRow>
  )
}
