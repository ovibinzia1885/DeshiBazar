import { useQueryClient } from '@tanstack/react-query'
import { Button, Card, FormMessage, Input, notify, PageTitle, useSubmit } from '../components/ui'
import { api } from '../lib/api'
import { sessionQuery, useSession } from '../lib/queries'

export function ProfilePage() {
  const client = useQueryClient()
  const user = useSession().data?.user
  const profile = useSubmit()
  const password = useSubmit()
  if (!user) return null
  const refresh = () => client.invalidateQueries({ queryKey: sessionQuery.queryKey })
  return (
    <>
      <PageTitle>Profile</PageTitle>
      <Card title="Your details" className="max-w-xl">
        <form className="space-y-4" onSubmit={profile.onSubmit(async (v) => {
          await api('/account/profile', 'PUT', v)
          await refresh()
          notify('Your details are saved')
        })}>
          <FormMessage>{profile.message}</FormMessage>
          <Input label="Full name" name="name" autoComplete="name" defaultValue={user.name} error={profile.fields.name} />
          <Input label="Phone number" name="phone" type="tel" autoComplete="tel" defaultValue={user.phone ?? ''} error={profile.fields.phone} />
          <Input label="Username" value={user.username} readOnly />
          <Input label="Email" value={user.email} readOnly hint="Username and email cannot be changed." />
          <Button type="submit" busy={profile.busy}>Save details</Button>
        </form>
      </Card>
      <Card title={user.hasPassword ? 'Change password' : 'Set a password'} className="max-w-xl">
        <form className="space-y-4" onSubmit={password.onSubmit(async (v, form) => {
          await api('/account/password', 'PUT', v)
          form.reset()
          await refresh()
          notify('Your password is saved')
        })}>
          <FormMessage>{password.message}</FormMessage>
          {user.hasPassword && <Input label="Current password" name="currentPassword" type="password" autoComplete="current-password" error={password.fields.currentPassword} />}
          <Input label="New password" name="newPassword" type="password" autoComplete="new-password" error={password.fields.newPassword} hint="At least 8 characters" />
          <Input label="New password again" name="confirmPassword" type="password" autoComplete="new-password" error={password.fields.confirmPassword} />
          <Button type="submit" busy={password.busy}>Save password</Button>
        </form>
      </Card>
    </>
  )
}
