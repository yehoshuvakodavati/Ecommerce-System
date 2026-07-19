import { Outlet, Link, NavLink } from 'react-router-dom'
import { Package, LayoutDashboard, ArrowLeft, Store } from 'lucide-react'

const NAV = [
  { to: '/admin', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/admin/products', label: 'Products', icon: Package, end: false },
]

/**
 * Admin shell with a sidebar. The customer-facing store lives at `/`;
 * admin pages live under `/admin/*` and render their content via <Outlet/>.
 */
export default function AdminLayout() {
  return (
    <div className="min-h-screen bg-dark-900 text-white">
      <div className="mx-auto flex max-w-7xl">
        {/* Sidebar */}
        <aside className="sticky top-0 hidden h-screen w-60 shrink-0 flex-col border-r border-white/10 bg-dark-800/40 p-4 backdrop-blur-xl md:flex">
          <Link to="/admin" className="mb-8 flex items-center gap-2 px-2">
            <span className="text-lg font-bold gradient-text">Admin</span>
          </Link>
          <nav className="flex flex-1 flex-col gap-1">
            {NAV.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) =>
                  `flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm transition ${
                    isActive
                      ? 'bg-brand-500/20 text-brand-300'
                      : 'text-white/60 hover:bg-white/5 hover:text-white'
                  }`
                }
              >
                <item.icon size={18} /> {item.label}
              </NavLink>
            ))}
          </nav>
          <div className="space-y-1 border-t border-white/10 pt-3">
            <Link to="/" className="flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm text-white/60 transition hover:bg-white/5 hover:text-white">
              <Store size={18} /> View store
            </Link>
            <Link to="/" className="flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm text-white/40 transition hover:bg-white/5 hover:text-white">
              <ArrowLeft size={18} /> Exit admin
            </Link>
          </div>
        </aside>

        {/* Mobile top bar */}
        <div className="flex flex-1 flex-col">
          <header className="flex items-center gap-2 border-b border-white/10 bg-dark-800/60 px-4 py-3 backdrop-blur-xl md:hidden">
            <Link to="/admin" className="flex items-center gap-2">
              <LayoutDashboard size={18} className="text-brand-400" />
              <span className="font-bold gradient-text">Admin</span>
            </Link>
            <Link to="/" className="ml-auto text-sm text-white/50">Store →</Link>
          </header>
          <main className="flex-1">
            <Outlet />
          </main>
        </div>
      </div>
    </div>
  )
}
