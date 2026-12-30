import { Link, useNavigate, useSearchParams } from 'react-router'
import { Button, Card, FormMessage, Input, PageTitle, useSubmit } from '../components/ui'
import { api } from '../lib/api'
import { safeNext } from '../lib/format'
import { GoogleButton, useSignIn } from './LoginPage'

export function RegisterPage() {
  const next = safeNext(useSearchParams()[0].get('next'))
  const navigate = useNavigate()
  const signIn = useSignIn()
  const form = useSubmit()
  return (
    <div className="mx-auto max-w-md space-y-6">
      <PageTitle>Create an account</PageTitle>
      <Card className="space-y-5">
        <GoogleButton />
        <form className="space-y-4" noValidate onSubmit={form.onSubmit(async (v) => {
          await api('/auth/register', 'POST', v)
          await signIn(v.username, v.password)
          navigate(next, { replace: true })
        })}>
          <FormMessage>{form.message}</FormMessage>
          <Input required label="Full name" name="name" autoComplete="name" error={form.fields.name} />
          <Input required label="Username" name="username" autoComplete="username" autoCapitalize="none" error={form.fields.username} hint="Letters, digits, dot or underscore" />
          <Input required label="Phone number" name="phone" type="tel" autoComplete="tel" placeholder="01712345678" error={form.fields.phone} />
          <Input label="Email (optional)" name="email" type="email" autoComplete="email" error={form.fields.email} />
          <Input required label="Password" name="password" type="password" autoComplete="new-password" error={form.fields.password} hint="At least 8 characters" />
          <Input required label="Password again" name="confirmPassword" type="password" autoComplete="new-password" error={form.fields.confirmPassword} />
          <Button type="submit" busy={form.busy} className="w-full">Create account</Button>
        </form>
      </Card>
      <p className="text-center">Already have an account? <Link to={`/login?next=${encodeURIComponent(next)}`} className="font-semibold text-brand-700 underline">Sign in</Link></p>
    </div>
  )
}
