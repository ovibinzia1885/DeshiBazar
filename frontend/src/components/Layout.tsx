import { Drawer } from '@base-ui/react/drawer'
import { Menu as BaseMenu } from '@base-ui/react/menu'
import { NavigationMenu } from '@base-ui/react/navigation-menu'
import { ChevronDown, Menu, Search, ShoppingBag, Sparkles, UserRound, X } from 'lucide-react'
import { useState } from 'react'
import { Link, Outlet, ScrollRestoration, useNavigate, useSearchParams } from 'react-router'
import { api } from '../lib/api'
import { taka } from '../lib/format'
import { useCatalog, useResetSession, useSession } from '../lib/queries'
import type { Category } from '../lib/types'
import { cx, notifyError } from './ui'

const typeLink = (c: Category, type?: number) => `/products?category=${c.slug}${type ? `&type=${type}` : ''}`
/** Types without products stay hidden until the admin adds a product. */
const usedTypes = (c: Category) => c.subcategories.filter((s) => s.products > 0)

export function Layout() {
  return (
    <div className="flex min-h-dvh flex-col">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:z-50 focus:m-2 focus:rounded-lg focus:bg-white focus:p-3">Skip to content</a>
      <Header />
      <main id="main" className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 sm:py-8"><Outlet /></main>
      <Footer />
      <ScrollRestoration />
    </div>
  )
}

function Header() {
  const session = useSession()
  const categories = useCatalog().data?.categories ?? []
  const count = session.data?.cartCount ?? 0
  return (
    <header className="sticky top-0 z-30 border-b border-stone-200 bg-white">
      <div className="mx-auto flex max-w-7xl flex-wrap items-center gap-x-0 px-4 pt-2 sm:gap-x-4 sm:px-6 lg:flex-nowrap">
        <MobileMenu categories={categories} />
        <Link to="/" className="flex min-h-11 items-center text-2xl font-bold text-brand-700">Deshi<span className="text-holud-500">Bazar</span></Link>
        <SearchBox className="order-last w-full pb-2 lg:order-none lg:mx-auto lg:max-w-xl lg:pb-0" />
        <div className="ml-auto flex items-center gap-1 lg:ml-0">
          <AccountMenu />
          <Link to="/cart" className="relative flex min-h-11 items-center gap-2 rounded-lg px-3 font-semibold hover:bg-brand-50">
            <ShoppingBag className="size-5" aria-hidden />
            <span className="max-sm:sr-only">Cart</span>
            {count > 0 && <span className="grid h-6 min-w-6 place-items-center rounded-full bg-holud-400 px-1.5 text-sm text-brand-900" aria-label={`${count} items`}>{count}</span>}
          </Link>
        </div>
      </div>
      <DesktopMenu categories={categories} />
    </header>
  )
}

function SearchBox({ className }: { className?: string }) {
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const q = params.get('q') ?? ''
  return (
    <form role="search" key={q} className={cx('relative', className)} onSubmit={(e) => {
      e.preventDefault()
      const text = String(new FormData(e.currentTarget).get('q')).trim()
      navigate(text ? `/products?q=${encodeURIComponent(text)}` : '/products')
    }}>
      <input name="q" type="search" defaultValue={q} aria-label="Search products" placeholder="Search panjabi, silk, wallet, bag…"
        className="min-h-11 w-full rounded-lg border border-stone-300 bg-stone-50 pr-12 pl-4 placeholder:text-stone-500 focus:bg-white focus:outline-2 focus:outline-brand-600" />
      <button type="submit" aria-label="Search" className="absolute top-0 right-0 grid size-11 place-items-center text-brand-700"><Search className="size-5" aria-hidden /></button>
    </form>
  )
}

const NAV_ITEM = 'flex min-h-11 items-center gap-1 rounded-lg px-3 font-semibold hover:bg-brand-50 hover:text-brand-700 data-popup-open:bg-brand-50 data-popup-open:text-brand-700'
const DROP_LINK = 'flex min-h-9 items-center justify-between gap-6 rounded-md px-2 text-stone-700 hover:bg-brand-50 hover:text-brand-700'

function DesktopMenu({ categories }: { categories: Category[] }) {
  return (
    <NavigationMenu.Root className="mx-auto hidden max-w-7xl px-3 py-1 lg:block" aria-label="Products">
      <NavigationMenu.List className="flex items-center gap-1">
        <NavigationMenu.Item>
          <NavigationMenu.Trigger className={NAV_ITEM}>All products<ChevronDown className="size-4" aria-hidden /></NavigationMenu.Trigger>
          <NavigationMenu.Content className="grid grid-cols-5 gap-4 p-6">
            {categories.map((c) => (
              <div key={c.id} className="min-w-36">
                <MenuLink to={typeLink(c)} className="flex min-h-9 items-center px-2 text-lg font-bold text-brand-700 hover:underline">{c.name}</MenuLink>
                {usedTypes(c).map((s) => <MenuLink key={s.id} to={typeLink(c, s.id)} className={DROP_LINK}>{s.name}<Count n={s.products} /></MenuLink>)}
              </div>
            ))}
            <MenuLink to="/products" className="col-span-full rounded-lg bg-brand-50 px-4 py-3 text-center font-semibold text-brand-700 hover:bg-brand-100">See every product</MenuLink>
          </NavigationMenu.Content>
        </NavigationMenu.Item>
        {categories.map((c) => (
          <NavigationMenu.Item key={c.id}>
            <NavigationMenu.Trigger className={NAV_ITEM}>{c.name}<ChevronDown className="size-4" aria-hidden /></NavigationMenu.Trigger>
            <NavigationMenu.Content className="w-64 p-3">
              <MenuLink to={typeLink(c)} className={cx(DROP_LINK, 'font-semibold')}>All {c.name}</MenuLink>
              {usedTypes(c).map((s) => <MenuLink key={s.id} to={typeLink(c, s.id)} className={DROP_LINK}>{s.name}<Count n={s.products} /></MenuLink>)}
            </NavigationMenu.Content>
          </NavigationMenu.Item>
        ))}
        <NavigationMenu.Item className="ml-auto">
          <Link to="/advisor" className={NAV_ITEM}><Sparkles className="size-4 text-holud-500" aria-hidden />AI Review</Link>
        </NavigationMenu.Item>
        <NavigationMenu.Item><Link to="/support" className={NAV_ITEM}>Complaint &amp; return</Link></NavigationMenu.Item>
      </NavigationMenu.List>
      <NavigationMenu.Portal>
        <NavigationMenu.Positioner sideOffset={4} align="start" collisionPadding={16} className="z-40">
          <NavigationMenu.Popup className="rounded-xl border border-stone-200 bg-white shadow-xl">
            <NavigationMenu.Viewport />
          </NavigationMenu.Popup>
        </NavigationMenu.Positioner>
      </NavigationMenu.Portal>
    </NavigationMenu.Root>
  )
}

const Count = ({ n }: { n: number }) => <span className="text-sm text-stone-500">{n}</span>

function MenuLink({ to, className, children }: { to: string; className?: string; children: React.ReactNode }) {
  return <NavigationMenu.Link closeOnClick render={<Link to={to} />} className={className}>{children}</NavigationMenu.Link>
}

function MobileMenu({ categories }: { categories: Category[] }) {
  const [open, setOpen] = useState(false)
  const close = () => setOpen(false)
  const row = 'flex min-h-11 items-center justify-between rounded-lg px-3 hover:bg-brand-50'
  return (
    <Drawer.Root open={open} onOpenChange={setOpen} swipeDirection="left">
      <Drawer.Trigger aria-label="Open menu" className="-ml-2 grid size-11 place-items-center rounded-lg hover:bg-brand-50 lg:hidden"><Menu className="size-6" aria-hidden /></Drawer.Trigger>
      <Drawer.Portal>
        <Drawer.Backdrop className="fixed inset-0 z-40 bg-stone-900/50 transition-opacity data-ending-style:opacity-0 data-starting-style:opacity-0" />
        <Drawer.Viewport className="fixed inset-0 z-50">
          <Drawer.Popup className="h-dvh w-80 max-w-[85vw] overflow-y-auto bg-white p-4 shadow-xl transition-transform outline-none data-ending-style:-translate-x-full data-starting-style:-translate-x-full">
            <Drawer.Content>
              <div className="mb-2 flex items-center justify-between">
                <Drawer.Title className="px-3 text-lg font-bold">All products</Drawer.Title>
                <Drawer.Close aria-label="Close menu" className="grid size-11 place-items-center rounded-lg hover:bg-stone-100"><X className="size-5" aria-hidden /></Drawer.Close>
              </div>
              <nav aria-label="Products">
                <Link to="/products" onClick={close} className={cx(row, 'font-semibold')}>See every product</Link>
                {categories.map((c) => (
                  <details key={c.id} className="group">
                    <summary className={cx(row, 'cursor-pointer list-none font-semibold')}>{c.name}<ChevronDown className="size-4 transition-transform group-open:rotate-180" aria-hidden /></summary>
                    <div className="mb-2 ml-3 border-l border-stone-200 pl-2">
                      <Link to={typeLink(c)} onClick={close} className={row}>All {c.name}</Link>
                      {usedTypes(c).map((s) => <Link key={s.id} to={typeLink(c, s.id)} onClick={close} className={row}>{s.name}<Count n={s.products} /></Link>)}
                    </div>
                  </details>
                ))}
                <hr className="my-3 border-stone-200" />
                <Link to="/advisor" onClick={close} className={cx(row, 'font-semibold')}>AI Review</Link>
                <Link to="/support" onClick={close} className={cx(row, 'font-semibold')}>Complaint &amp; return</Link>
              </nav>
            </Drawer.Content>
          </Drawer.Popup>
        </Drawer.Viewport>
      </Drawer.Portal>
    </Drawer.Root>
  )
}

export function useSignOut() {
  const reset = useResetSession()
  const navigate = useNavigate()
  return async () => {
    try {
      await api('/auth/logout', 'POST')
      navigate('/')
      await reset()
    } catch (e) {
      notifyError(e)
    }
  }
}

function AccountMenu() {
  const { data } = useSession()
  const signOut = useSignOut()
  if (!data) return null
  if (!data.user) {
    return <Link to="/login" className="flex min-h-11 items-center gap-2 rounded-lg px-3 font-semibold hover:bg-brand-50"><UserRound className="size-5" aria-hidden />Sign in</Link>
  }
  const item = 'flex min-h-10 items-center rounded-md px-3 outline-none data-highlighted:bg-brand-50 data-highlighted:text-brand-700'
  const links: [string, string][] = [['/orders', 'My orders'], ['/addresses', 'My addresses'], ['/profile', 'Profile'], ['/support', 'Complaint & return']]
  return (
    <BaseMenu.Root>
      <BaseMenu.Trigger className="flex min-h-11 items-center gap-2 rounded-lg px-3 font-semibold hover:bg-brand-50">
        <UserRound className="size-5" aria-hidden /><span className="max-w-32 truncate max-sm:sr-only">{data.user.name}</span><ChevronDown className="size-4" aria-hidden />
      </BaseMenu.Trigger>
      <BaseMenu.Portal>
        <BaseMenu.Positioner sideOffset={4} align="end" className="z-40 outline-none">
          <BaseMenu.Popup className="w-56 rounded-xl border border-stone-200 bg-white p-2 shadow-xl outline-none">
            {data.user.admin && <BaseMenu.LinkItem closeOnClick render={<Link to="/admin" />} className={cx(item, 'font-semibold')}>Admin panel</BaseMenu.LinkItem>}
            {links.map(([to, label]) => <BaseMenu.LinkItem key={to} closeOnClick render={<Link to={to} />} className={item}>{label}</BaseMenu.LinkItem>)}
            <BaseMenu.Item onClick={signOut} className={cx(item, 'cursor-pointer')}>Sign out</BaseMenu.Item>
          </BaseMenu.Popup>
        </BaseMenu.Positioner>
      </BaseMenu.Portal>
    </BaseMenu.Root>
  )
}

function Footer() {
  const { data } = useCatalog()
  const link = 'inline-flex min-h-9 items-center hover:text-white hover:underline'
  return (
    <footer className="mt-10 bg-brand-900 text-brand-100">
      <div className="mx-auto grid max-w-7xl gap-8 px-4 py-10 sm:grid-cols-2 sm:px-6 lg:grid-cols-3">
        <div>
          <p className="text-xl font-bold text-white">DeshiBazar</p>
          <p className="mt-2 max-w-xs">Panjabi, than kapor, wallets, belts and bags, delivered all over Bangladesh.</p>
        </div>
        <nav aria-label="Footer" className="flex flex-col items-start">
          {data?.categories.map((c) => <Link key={c.id} to={typeLink(c)} className={link}>{c.name}</Link>)}
          <Link to="/support" className={link}>Complaint &amp; return</Link>
        </nav>
        {data && (
          <div>
            <p className="font-semibold text-white">Delivery</p>
            <p>Inside Dhaka {taka(data.deliveryInsideDhaka)}</p>
            <p>Outside Dhaka {taka(data.deliveryOutsideDhaka)}</p>
            {data.couriers.length > 0 && <p>Than kapor: charge of the courier you choose</p>}
            <p className="mt-4 font-semibold text-white">Payment</p>
            <p>{data.payments.filter((p) => p.available).map((p) => p.label).join(', ')}</p>
          </div>
        )}
      </div>
    </footer>
  )
}
