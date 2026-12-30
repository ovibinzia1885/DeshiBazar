import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Star } from 'lucide-react'
import { useState } from 'react'
import { Button, cx, FormMessage, notify, Pager, Stars, Textarea, useSubmit } from '../components/ui'
import { api } from '../lib/api'
import { day } from '../lib/format'
import type { Review, Reviews } from '../lib/types'

export function ReviewSection({ productId }: { productId: number }) {
  const [page, setPage] = useState(0)
  const { data } = useQuery({ queryKey: ['reviews', productId, page], queryFn: () => api<Reviews>(`/products/${productId}/reviews?page=${page}`) })
  if (!data) return null
  return (
    <section id="reviews" className="grid gap-8 lg:grid-cols-[20rem_1fr] lg:gap-14">
      <div className="space-y-4">
        <h2 className="text-2xl font-bold">Reviews</h2>
        {data.total > 0 && <p className="flex items-center gap-3"><span className="text-4xl font-bold">{data.rating.toFixed(1)}</span><Stars rating={data.rating} reviews={data.total} /></p>}
        {data.canReview ? <ReviewForm key={data.mine?.id} productId={productId} mine={data.mine} />
          : <p className="text-stone-600">Customers can write a review after they receive the product.</p>}
      </div>
      <div>
        {data.total === 0 ? <p className="rounded-xl bg-stone-50 p-6 text-stone-600">No reviews yet.</p> : (
          <ul className="divide-y divide-stone-200">
            {data.page.items.map((r) => (
              <li key={r.id} className="space-y-1 py-5 first:pt-0">
                <p className="flex flex-wrap items-center gap-x-3"><strong>{r.customerName}</strong><Stars rating={r.rating} /><span className="text-sm text-stone-500">{day(r.createdAt)}</span></p>
                <p className="max-w-prose break-words whitespace-pre-line">{r.comment}</p>
              </li>
            ))}
          </ul>
        )}
        <Pager page={page} pages={data.page.pages} onChange={setPage} />
      </div>
    </section>
  )
}

function ReviewForm({ productId, mine }: { productId: number; mine: Review | null }) {
  const client = useQueryClient()
  const [rating, setRating] = useState(mine?.rating ?? 0)
  const form = useSubmit()
  return (
    <form className="space-y-4 rounded-xl border border-stone-200 p-4" onSubmit={form.onSubmit(async (v) => {
      await api(`/account/reviews/${productId}`, 'PUT', { rating, comment: v.comment })
      notify('Thank you for your review')
      await Promise.all([client.invalidateQueries({ queryKey: ['reviews', productId] }), client.invalidateQueries({ queryKey: ['product', String(productId)] })])
    })}>
      <h3 className="font-bold">{mine ? 'Change your review' : 'Write a review'}</h3>
      <FormMessage>{form.message && !Object.keys(form.fields).length ? form.message : ''}</FormMessage>
      <fieldset>
        <legend className="font-medium">Your rating</legend>
        <div className="-ml-2 flex">
          {[1, 2, 3, 4, 5].map((n) => (
            <label key={n} className="grid size-11 cursor-pointer place-items-center rounded-lg has-focus-visible:outline-2 has-focus-visible:outline-brand-600">
              <input type="radio" name="rating" value={n} checked={rating === n} onChange={() => setRating(n)} className="sr-only" aria-label={`${n} star${n > 1 ? 's' : ''}`} />
              <Star aria-hidden className={cx('size-7', n <= rating ? 'fill-holud-400 text-holud-500' : 'fill-stone-100 text-stone-400')} />
            </label>
          ))}
        </div>
        {form.fields.rating && <p className="text-sm font-medium text-red-700">{form.fields.rating}</p>}
      </fieldset>
      <Textarea label="Your review" name="comment" maxLength={1000} defaultValue={mine?.comment} error={form.fields.comment} />
      <Button type="submit" busy={form.busy}>Send review</Button>
    </form>
  )
}
