import { ExternalLink, FolderTree, House, LogOut, MessageSquareWarning, Package, Settings, ShoppingBag, Star, Users } from 'lucide-react'
import { NavLink, Route, Routes } from 'react-router'
import { useSignOut } from '../components/Layout'
import { SignedIn } from '../components/SignedIn'
import { cx, Empty } from '../components/ui'
import { AdminOrderPage, AdminOrdersPage } from './AdminOrders'
import { CustomersPage, DashboardPage, ReviewsPage } from './AdminLists'
import { ProductFormPage } from './ProductForm'
import { AdminProductsPage } from './AdminProducts'
import { AdminSupportPage } from './AdminSupport'
import { SettingsPage } from './SettingsPage'
import { TypesPage } from './TypesPage'

const LINKS = [
  { to: '/admin', label: 'Dashboard', icon: House }, { to: '/admin/products', label: 'Products', icon: Package },
  { to: '/admin/types', label: 'Product types', icon: FolderTree }, { to: '/admin/orders', label: 'Orders', icon: ShoppingBag },
  { to: '/admin/support', label: 'Complaints & returns', icon: MessageSquareWarning }, { to: '/admin/reviews', label: 'Reviews', icon: Star },
  { to: '/admin/customers', label: 'Customers', icon: Users }, { to: '/admin/settings', label: 'Charges & payment', icon: Settings },
]
const ROW = 'flex min-h-11 shrink-0 items-center gap-3 rounded-lg px-3 font-semibold whitespace-nowrap'

export function Component() {
  return <SignedIn admin><AdminApp /></SignedIn>
}

function AdminApp() {
  const signOut = useSignOut()
  return (
    <div className="min-h-dvh bg-stone-50 lg:grid lg:grid-cols-[16rem_1fr]">
      <aside className="bg-brand-900 text-brand-100 lg:sticky lg:top-0 lg:h-dvh lg:overflow-y-auto">
        <p className="px-6 pt-4 pb-2 text-xl font-bold text-white lg:pt-6">DeshiBazar admin</p>
        <nav aria-label="Admin" className="flex gap-1 relative overflow-x-auto p-3 lg:flex-col">
          {LINKS.map(({ to, label, icon: Icon }) => (
            <NavLink key={to} to={to} end={to === '/admin'} className={({ isActive }) => cx(ROW, isActive ? 'bg-white text-brand-900' : 'hover:bg-white/10')}><Icon className="size-5" aria-hidden />{label}</NavLink>
          ))}
          <NavLink to="/" end className={cx(ROW, 'hover:bg-white/10 lg:mt-6')}><ExternalLink className="size-5" aria-hidden />See the shop</NavLink>
          <button type="button" onClick={signOut} className={cx(ROW, 'hover:bg-white/10')}><LogOut className="size-5" aria-hidden />Sign out</button>
        </nav>
      </aside>
      <main className="min-w-0 space-y-6 p-4 sm:p-8">
        <Routes>
          <Route index element={<DashboardPage />} />
          <Route path="products" element={<AdminProductsPage />} />
          <Route path="products/new" element={<ProductFormPage key="new" />} />
          <Route path="products/:id" element={<ProductFormPage />} />
          <Route path="types" element={<TypesPage />} />
          <Route path="orders" element={<AdminOrdersPage />} />
          <Route path="orders/:id" element={<AdminOrderPage />} />
          <Route path="support" element={<AdminSupportPage />} />
          <Route path="reviews" element={<ReviewsPage />} />
          <Route path="customers" element={<CustomersPage />} />
          <Route path="settings" element={<SettingsPage />} />
          <Route path="*" element={<Empty page title="We could not find this page" />} />
        </Routes>
      </main>
    </div>
  )
}
