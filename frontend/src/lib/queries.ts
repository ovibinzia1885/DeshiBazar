import { queryOptions, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from './api'
import type { Address, Cart, Catalog, Order, Session } from './types'

export const sessionQuery = queryOptions({ queryKey: ['session'], queryFn: () => api<Session>('/session') })
export const catalogQuery = queryOptions({ queryKey: ['catalog'], queryFn: () => api<Catalog>('/catalog') })
export const cartQuery = queryOptions({ queryKey: ['cart'], queryFn: () => api<Cart>('/cart') })
export const addressesQuery = queryOptions({ queryKey: ['addresses'], queryFn: () => api<Address[]>('/account/addresses') })
export const orderQuery = (number: string) =>
  queryOptions({ queryKey: ['orders', number], queryFn: () => api<Order>(`/orders/${encodeURIComponent(number)}`) })

export const useSession = () => useQuery(sessionQuery)
export const useCatalog = () => useQuery(catalogQuery)

/** Changes the cart; every answer is the new cart. */
export function useCartChange() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (change: { path?: string; method: 'POST' | 'PUT' | 'DELETE'; body?: unknown }) =>
      api<Cart>('/cart' + (change.path ?? ''), change.method, change.body),
    onSuccess: (cart) => {
      client.setQueryData(cartQuery.queryKey, cart)
      client.setQueryData(sessionQuery.queryKey, (s) => s && { ...s, cartCount: cart.count })
    },
    onError: () => client.invalidateQueries({ queryKey: cartQuery.queryKey }),
  })
}

/** Forgets everything about the previous user, after signing in or out. */
export function useResetSession() {
  const client = useQueryClient()
  return async () => {
    client.removeQueries({ predicate: (q) => q.queryKey[0] !== 'session' && q.queryKey[0] !== 'catalog' })
    await client.invalidateQueries({ queryKey: sessionQuery.queryKey })
  }
}
