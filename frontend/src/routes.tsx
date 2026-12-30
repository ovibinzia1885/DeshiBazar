import { Navigate, Outlet, useLocation, type RouteObject } from 'react-router'
import { AccountLayout } from './components/AccountLayout'
import { Layout } from './components/Layout'
import { ButtonLink, Button, Empty, Waiting } from './components/ui'
import { useSession } from './lib/queries'
import { AddressesPage } from './pages/AddressesPage'
import { AdvisorPage } from './pages/AdvisorPage'
import { CardTestPage } from './pages/CardTestPage'
import { CartPage } from './pages/CartPage'
import { CheckoutPage } from './pages/CheckoutPage'
import { HomePage } from './pages/HomePage'
import { LoginPage } from './pages/LoginPage'
import { OrderPage } from './pages/OrderPage'
import { OrdersPage } from './pages/OrdersPage'
import { ProductPage } from './pages/ProductPage'
import { ProductsPage } from './pages/ProductsPage'
import { ProfilePage } from './pages/ProfilePage'
import { RegisterPage } from './pages/RegisterPage'
import { SupportPage } from './pages/SupportPage'

/** The backend checks the same again for every request. This only shows the right page. */
function SignedIn({ admin }: { admin?: boolean }) {
  const session = useSession()
  const location = useLocation()
  if (!session.data) return <Waiting query={session} />
  if (!session.data.user) return <Navigate replace to={`/login?next=${encodeURIComponent(location.pathname + location.search)}`} />
  if (admin && !session.data.user.admin) {
    return <Empty title="This page is only for the shop admin"><ButtonLink to="/">Go to the shop</ButtonLink></Empty>
  }
  return <Outlet />
}

function NotFound() {
  return <Empty title="We could not find this page" text="The address may be wrong, or the page was removed."><ButtonLink to="/products">See all products</ButtonLink></Empty>
}

function Crashed() {
  return <div className="p-6"><Empty title="Something went wrong" text="Please load the page again."><Button onClick={() => window.location.reload()}>Load again</Button></Empty></div>
}

export const routes: RouteObject[] = [
  {
    element: <Layout />,
    errorElement: <Crashed />,
    children: [
      { path: '/', element: <HomePage /> },
      { path: '/products', element: <ProductsPage /> },
      { path: '/product/:id', element: <ProductPage /> },
      { path: '/advisor', element: <AdvisorPage /> },
      { path: '/cart', element: <CartPage /> },
      { path: '/login', element: <LoginPage /> },
      { path: '/register', element: <RegisterPage /> },
      {
        element: <SignedIn />,
        children: [
          { path: '/checkout', element: <CheckoutPage /> },
          { path: '/pay/:number', element: <CardTestPage /> },
          {
            element: <AccountLayout />,
            children: [
              { path: '/orders', element: <OrdersPage /> },
              { path: '/orders/:number', element: <OrderPage /> },
              { path: '/addresses', element: <AddressesPage /> },
              { path: '/profile', element: <ProfilePage /> },
              { path: '/support', element: <SupportPage /> },
            ],
          },
        ],
      },
      { path: '*', element: <NotFound /> },
    ],
  },
  {
    path: '/admin',
    element: <SignedIn admin />,
    errorElement: <Crashed />,
    // Customers never download the admin pages.
    children: [{ path: '*', lazy: () => import('./admin/AdminApp') }],
  },
]
