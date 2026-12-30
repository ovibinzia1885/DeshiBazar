import { useMutation } from '@tanstack/react-query'
import { Sparkles } from 'lucide-react'
import { useEffect } from 'react'
import { useNavigate, useSearchParams } from 'react-router'
import { Price, ProductImage } from '../components/ProductCard'
import { ProductGrid } from '../components/ProductGrid'
import { Badge, Button, ButtonLink, Empty, Loading, PageTitle, Stars } from '../components/ui'
import { api } from '../lib/api'
import type { Advice } from '../lib/types'

/** Asks which product is the best; the answer is on the AI Review page. */
export function AdvisorBox({ question = '' }: { question?: string }) {
  const navigate = useNavigate()
  return (
    <section className="rounded-2xl bg-holud-100 p-6 sm:p-8">
      <h2 className="flex items-center gap-2 text-2xl font-bold"><Sparkles className="size-6 text-brand-700" aria-hidden />Which one is best?</h2>
      <p className="mt-1 text-stone-700">Write a product name or what you need it for. We compare rating, price and stock for you.</p>
      <form key={question} className="mt-4 flex flex-col gap-3 sm:flex-row" onSubmit={(e) => {
        e.preventDefault()
        const q = String(new FormData(e.currentTarget).get('question')).trim()
        if (q) navigate(`/advisor?q=${encodeURIComponent(q)}`)
      }}>
        <input name="question" required maxLength={200} defaultValue={question} aria-label="Product name or need" placeholder="Holud panjabi, leather wallet…"
          className="min-h-11 flex-1 rounded-lg border border-stone-300 bg-white px-4 placeholder:text-stone-500 focus:outline-2 focus:outline-brand-600" />
        <Button type="submit">Find the best</Button>
      </form>
    </section>
  )
}

export function AdvisorPage() {
  const question = useSearchParams()[0].get('q')?.trim() ?? ''
  const { mutate, data, error, isPending } = useMutation({ mutationFn: (query: string) => api<Advice>('/advisor', 'POST', { query }) })
  useEffect(() => {
    if (question) mutate(question)
  }, [question, mutate])
  return (
    <div className="space-y-8">
      <PageTitle>AI Review</PageTitle>
      <AdvisorBox question={question} />
      <div aria-live="polite">
        {question && isPending && <Loading />}
        {question && error && <Empty title="No answer right now" text={error.message}><Button onClick={() => mutate(question)}>Try again</Button></Empty>}
        {question && data && !isPending && (data.best ? <Answer advice={data} /> : <Empty title="Nothing found" text={data.reason} />)}
      </div>
    </div>
  )
}

function Answer({ advice }: { advice: Advice }) {
  const best = advice.best!
  return (
    <div className="space-y-10">
      <section className="grid gap-6 rounded-2xl border border-stone-200 p-5 sm:grid-cols-[14rem_1fr] sm:p-6">
        <ProductImage src={best.image} alt={best.name} eager />
        <div className="flex flex-col items-start gap-3">
          <Badge tone="green">{advice.ai ? 'Chosen by AI' : 'Chosen by our own ranking'}</Badge>
          <h2 className="text-2xl font-bold">{best.name}</h2>
          {best.reviews > 0 && <Stars rating={best.rating} reviews={best.reviews} />}
          <Price product={best} large />
          <p className="max-w-prose text-lg">{advice.reason}</p>
          <ButtonLink to={`/product/${best.id}`}>See this product</ButtonLink>
        </div>
      </section>
      {advice.others.length > 0 && <section><h2 className="mb-5 text-xl font-bold">Also good</h2><ProductGrid label="Also good" products={advice.others} /></section>}
    </div>
  )
}
