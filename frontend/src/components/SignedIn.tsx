import type { ReactNode } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router'
import { useSession } from '../lib/queries'
import { ButtonLink, Empty, Waiting } from './ui'

/** The backend checks the same again for every request. This only shows the right page. */
export function SignedIn({ admin, children = <Outlet /> }: { admin?: boolean; children?: ReactNode }) {
  const session = useSession()
  const location = useLocation()
  if (!session.data) return <Waiting query={session} />
  if (!session.data.user) return <Navigate replace to={`/login?next=${encodeURIComponent(location.pathname + location.search)}`} />
  if (admin && !session.data.user.admin) {
    return <Empty page title="This page is only for the shop admin"><ButtonLink to="/">Go to the shop</ButtonLink></Empty>
  }
  return children
}
