import type { RouteObject } from 'react-router'
import { AccountLayout } from './components/AccountLayout'
import { Layout } from './components/Layout'
import { SignedIn } from './components/SignedIn'
import { Button, ButtonLink, Empty, Loading } from './components/ui'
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

function NotFound() {
  return <Empty page title="We could not find this page" text="The address may be wrong, or the page was removed."><ButtonLink to="/products">See all products</ButtonLink></Empty>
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
    path: '/admin/*',
    hydrateFallbackElement: <Loading />,
    errorElement: <Crashed />,
    // Customers never download the admin pages.
    lazy: () => import('./admin/AdminApp'),
  },
]
