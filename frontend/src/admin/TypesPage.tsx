import { useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Button, Card, ConfirmButton, Dialog, FormMessage, Input, PageTitle, useSubmit, Waiting } from '../components/ui'
import { api } from '../lib/api'
import { catalogQuery, useCatalog } from '../lib/queries'
import type { Category, Subcategory } from '../lib/types'

/** The types are the entries of the drop-down menus of the shop. */
export function TypesPage() {
  const client = useQueryClient()
  const catalog = useCatalog()
  const [editing, setEditing] = useState<{ category: Category; type?: Subcategory } | null>(null)
  const form = useSubmit()
  const refresh = () => client.invalidateQueries({ predicate: (q) => q.queryKey[0] !== 'session' })
  if (!catalog.data) return <Waiting query={catalog} />
  return (
    <>
      <div><PageTitle>Product types</PageTitle><p className="mt-1 max-w-prose text-stone-600">These are the entries in the menus of the shop. A new type appears in the menu when it has a product.</p></div>
      <div className="grid gap-6 xl:grid-cols-2">
        {catalog.data.categories.map((c) => (
          <Card key={c.id} title={c.name} action={<Button small look="outline" onClick={() => setEditing({ category: c })}>Add type</Button>}>
            <ul className="divide-y divide-stone-100">
              {c.subcategories.map((s) => (
                <li key={s.id} className="flex flex-wrap items-center gap-2 py-2">
                  <span className="mr-auto"><strong>{s.name}</strong> <span className="text-sm text-stone-600">{s.products} products</span></span>
                  <Button small look="quiet" aria-label={`Rename ${s.name}`} onClick={() => setEditing({ category: c, type: s })}>Rename</Button>
                  {s.products === 0 && <ConfirmButton small look="quiet" aria-label={`Delete ${s.name}`} title={`Delete "${s.name}"?`} text="No product uses this type." action="Delete" onConfirm={async () => { await api(`/admin/types/${s.id}`, 'DELETE'); await refresh() }}>Delete</ConfirmButton>}
                </li>
              ))}
            </ul>
          </Card>
        ))}
      </div>
      <Dialog open={!!editing} onClose={() => setEditing(null)} title={editing?.type ? 'Rename type' : `New type in ${editing?.category.name}`}>
        <form className="space-y-4" onSubmit={form.onSubmit(async (v) => {
          await api('/admin/types' + (editing!.type ? `/${editing!.type.id}` : ''), editing!.type ? 'PUT' : 'POST', { categoryId: editing!.category.id, name: v.name })
          await client.invalidateQueries({ queryKey: catalogQuery.queryKey })
          await refresh()
          setEditing(null)
        })}>
          <FormMessage>{form.fields.name ? '' : form.message}</FormMessage>
          <Input label="Name" name="name" maxLength={60} defaultValue={editing?.type?.name} error={form.fields.name} placeholder="For example Gaye Holud" />
          <Button type="submit" busy={form.busy}>Save type</Button>
        </form>
      </Dialog>
    </>
  )
}
