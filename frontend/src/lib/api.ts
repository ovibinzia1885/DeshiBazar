/** An answer of the backend that is not a success. fields has a message per form field. */
export class ApiError extends Error {
  constructor(readonly status: number, message: string, readonly fields: Record<string, string> = {}) {
    super(message)
  }
}

type Method = 'GET' | 'POST' | 'PUT' | 'DELETE'

export async function api<T = void>(path: string, method: Method = 'GET', body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (method !== 'GET') {
    headers['X-XSRF-TOKEN'] = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)?.[1] ?? ''
  }
  let payload: BodyInit | undefined
  if (body instanceof FormData || body instanceof URLSearchParams) {
    payload = body
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
    payload = JSON.stringify(body)
  }
  let response: Response
  try {
    response = await fetch('/api' + path, { method, headers, body: payload })
  } catch {
    throw new ApiError(0, 'We cannot reach the shop. Please check your internet connection.')
  }
  const isJson = response.headers.get('Content-Type')?.includes('json')
  const data = isJson ? await response.json() : undefined
  if (!response.ok) {
    throw new ApiError(response.status, data?.message ?? 'Something went wrong. Please try again.', data?.fields)
  }
  return data as T
}
