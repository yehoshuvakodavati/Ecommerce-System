import { Link, useNavigate } from 'react-router-dom'
import { Search, ShoppingCart, User, LayoutDashboard, Moon, Sun } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useCartStore, cartItemCount } from '../store/cartStore'
import { useAuth } from '../hooks/useAuth'

export default function Navbar() {
  const navigate = useNavigate()
  const [query, setQuery] = useState('')
  const [dark, setDark] = useState(true)
  const { cart, fetchCart } = useCartStore()
  const { user } = useAuth()
  const count = cartItemCount(cart)

  const canManage = user?.role === 'ADMIN' || user?.role === 'SELLER'

  useEffect(() => {
    fetchCart()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [localStorage.getItem('accessToken')])

  const toggleTheme = () => {
    const next = !dark
    setDark(next)
    document.documentElement.classList.toggle('dark', next)
  }

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault()
    if (query.trim()) {
      navigate(`/?q=${encodeURIComponent(query.trim())}`)
    }
  }

  return (
    <header className="sticky top-0 z-50 border-b border-white/10 bg-dark-900/80 backdrop-blur-xl">
      <div className="mx-auto flex max-w-7xl items-center gap-4 px-4 py-3">
        <Link to="/" className="flex items-center gap-2">
          <span className="text-xl font-bold gradient-text">CommerceFlow</span>
        </Link>

        <form onSubmit={handleSearch} className="flex flex-1 items-center">
          <div className="flex w-full max-w-2xl items-center rounded-xl border border-white/10 bg-white/5 focus-within:border-brand-400/50">
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search products..."
              className="w-full bg-transparent px-4 py-2.5 text-sm text-white placeholder:text-white/40 focus:outline-none"
            />
            <button
              type="submit"
              className="flex items-center gap-2 rounded-r-xl bg-brand-600 px-4 py-2.5 text-white transition hover:bg-brand-500"
            >
              <Search size={18} />
            </button>
          </div>
        </form>

        <nav className="flex items-center gap-4">
          {canManage && (
            <Link to="/admin/products" className="flex items-center gap-2 text-sm text-white/80 transition hover:text-white">
              <LayoutDashboard size={18} />
              <span className="hidden sm:inline">Admin</span>
            </Link>
          )}
          <button onClick={toggleTheme} className="text-white/60 transition hover:text-white" title="Toggle theme">
            {dark ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          <Link to="/profile" className="flex items-center gap-2 text-sm text-white/80 transition hover:text-white">
            <User size={18} />
            <span className="hidden sm:inline">Account</span>
          </Link>
          <Link to="/cart" className="relative flex items-center gap-2 text-sm text-white/80 transition hover:text-white">
            <ShoppingCart size={18} />
            <span className="hidden sm:inline">Cart</span>
            {count > 0 && (
              <span className="absolute -right-2 -top-2 flex h-5 min-w-[20px] items-center justify-center rounded-full bg-brand-600 px-1 text-xs font-semibold text-white">
                {count}
              </span>
            )}
          </Link>
        </nav>
      </div>
    </header>
  )
}
