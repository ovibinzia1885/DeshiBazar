import { NavLink, Outlet } from 'react-router'
import { cx } from './ui'

const LINKS = [['/orders', 'My orders'], ['/addresses', 'My addresses'], ['/profile', 'Profile'], ['/support', 'Complaint & return']]

export function AccountLayout() {
  return (
    <div className="grid gap-6 lg:grid-cols-[14rem_1fr] lg:gap-10">
      <nav aria-label="My account" className="flex gap-1 relative overflow-x-auto lg:flex-col">
        {LINKS.map(([to, label]) => (
          <NavLink key={to} to={to} className={({ isActive }) => cx('flex min-h-11 items-center rounded-lg px-4 font-semibold whitespace-nowrap',
            isActive ? 'bg-brand-50 text-brand-700' : 'text-stone-600 hover:bg-stone-100')}>{label}</NavLink>
        ))}
      </nav>
      <div className="min-w-0 space-y-6"><Outlet /></div>
    </div>
  )
}
