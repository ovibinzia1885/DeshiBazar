import { Link, Navigate, useNavigate, useSearchParams } from 'react-router'
import { Button, Card, FormMessage, Input, PageTitle, useSubmit, Waiting } from '../components/ui'
import { api, ApiError } from '../lib/api'
import { safeNext } from '../lib/format'
import { useResetSession, useSession } from '../lib/queries'

export function GoogleButton() {
  const { data } = useSession()
  if (!data?.googleLogin) return null
  return (
    <>
      <a href="/oauth2/authorization/google" className="flex min-h-11 items-center justify-center gap-3 rounded-lg border border-stone-300 px-5 font-semibold hover:bg-stone-50">
        <svg viewBox="0 0 48 48" className="size-5" aria-hidden>
          <path fill="#EA4335" d="M24 9.5c3.5 0 6.7 1.2 9.2 3.6l6.9-6.9C35.9 2.4 30.5 0 24 0 14.6 0 6.5 5.4 2.6 13.2l8 6.2C12.4 13.7 17.7 9.5 24 9.5z" />
          <path fill="#4285F4" d="M47 24.6c0-1.6-.2-3.1-.4-4.6H24v9h12.9c-.6 3-2.2 5.5-4.8 7.2l7.7 6C44.4 38 47 31.8 47 24.600z" />
          <path fill="#FBBC05" d="M10.5 28.600a14.5 14.5 0 0 1 0-9.200l-8-6.200a24 24 0 0 0 0 21.600l8-6.200z" />
          <path fill="#34A853" d="M24 48c6.5 0 11.9-2.1 15.9-5.800l-7.7-6c-2.2 1.5-4.9 2.3-8.2 2.3-6.3 0-11.6-4.2-13.5-9.900l-8 6.200C6.5 42.6 14.6 48 24 48z" />
        </svg>
        Continue with Google
      </a>
      <p className="flex items-center gap-3 text-sm text-stone-500 before:h-px before:flex-1 before:bg-stone-200 after:h-px after:flex-1 after:bg-stone-200">or</p>
    </>
  )
}

/** Signs in and forgets what belonged to the guest. */
export function useSignIn() {
  const reset = useResetSession()
  return async (login: string, password: string) => {
    await api('/auth/login', 'POST', new URLSearchParams({ login, password }))
    await reset()
  }
}

export function LoginPage() {
  const [params] = useSearchParams()
  const next = safeNext(params.get('next'))
  const session = useSession()
  const navigate = useNavigate()
  const signIn = useSignIn()
  const form = useSubmit()
  if (!session.data) return <Waiting query={session} />
  if (session.data.user) return <Navigate replace to={next} />
  return (
    <div className="mx-auto max-w-md space-y-6">
      <PageTitle>Sign in</PageTitle>
      <Card className="space-y-5">
        {params.get('error') === 'google' && <FormMessage>Signing in with Google did not work. Please try again or use your password.</FormMessage>}
        <GoogleButton />
        <form className="space-y-4" onSubmit={form.onSubmit(async (v) => {
          // Empty fields never reach the server, where they would count as a wrong try.
          const missing: Record<string, string> = {}
          if (!v.login?.trim()) missing.login = 'Enter your username, email or phone number'
          if (!v.password) missing.password = 'Enter your password'
          if (Object.keys(missing).length) throw new ApiError(400, '', missing)
          await signIn(v.login, v.password)
          navigate(next, { replace: true })
        })}>
          <FormMessage>{form.message}</FormMessage>
          <Input label="Username, email or phone number" name="login" autoComplete="username" autoCapitalize="none" required error={form.fields.login} />
          <Input label="Password" name="password" type="password" autoComplete="current-password" required error={form.fields.password} />
          <Button type="submit" busy={form.busy} className="w-full">Sign in</Button>
        </form>
      </Card>
      <p className="text-center">New here? <Link to={`/register?next=${encodeURIComponent(next)}`} className="font-semibold text-brand-700 underline">Create an account</Link></p>
    </div>
  )
}
