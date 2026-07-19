import { useEffect, useState, useCallback } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import {
  Plus, Search, Pencil, Trash2, Package, AlertCircle, ChevronLeft, ChevronRight,
  Star, Filter, X,
} from 'lucide-react'
import { productService, ProductSearchParams } from '../../services/productService'
import { useAuth } from '../../hooks/useAuth'
import type { Brand, Category, PageResponse, ProductStatus, ProductSummary } from '../../types/product'

const STATUS_STYLES: Record<ProductStatus, string> = {
  ACTIVE: 'bg-accent-emerald/20 text-accent-emerald border-accent-emerald/30',
  OUT_OF_STOCK: 'bg-amber-500/20 text-amber-400 border-amber-500/30',
  DISCONTINUED: 'bg-red-500/20 text-red-400 border-red-500/30',
}

export default function AdminProductsPage() {
  const navigate = useNavigate()
  const { user } = useAuth()

  const [data, setData] = useState<PageResponse<ProductSummary> | null>(null)
  const [categories, setCategories] = useState<Category[]>([])
  const [brands, setBrands] = useState<Brand[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [toast, setToast] = useState<{ type: 'success' | 'error'; msg: string } | null>(null)

  // Filters
  const [q, setQ] = useState('')
  const [categoryId, setCategoryId] = useState<number | ''>('')
  const [brandId, setBrandId] = useState<number | ''>('')
  const [status, setStatus] = useState<ProductStatus | ''>('')
  const [inStockOnly, setInStockOnly] = useState(false)
  const [sort, setSort] = useState('newest')
  const [page, setPage] = useState(0)
  const [showFilters, setShowFilters] = useState(false)

  const [deletingId, setDeletingId] = useState<number | null>(null)
  const size = 10

  const showToast = (type: 'success' | 'error', msg: string) => {
    setToast({ type, msg })
    setTimeout(() => setToast(null), 3500)
  }

  const fetchProducts = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const params: ProductSearchParams = {
        q: q || undefined,
        categoryId: categoryId || undefined,
        brandId: brandId || undefined,
        inStockOnly: inStockOnly || undefined,
        sort,
        page,
        size,
      }
      let result = await productService.listProducts(params)
      // Client-side status filter (status is a denormalized field not yet a
      // server query param); keep it in the UI for admin convenience.
      if (status) {
        const filtered = result.content.filter((p) => p.status === status)
        result = { ...result, content: filtered, totalElements: filtered.length }
      }
      setData(result)
    } catch (e) {
      setError('Failed to load products. Is the product-service running?')
    } finally {
      setLoading(false)
    }
  }, [q, categoryId, brandId, status, inStockOnly, sort, page])

  useEffect(() => {
    fetchProducts()
  }, [fetchProducts])

  useEffect(() => {
    productService.getCategories().then(setCategories).catch(() => {})
    productService.getBrands().then(setBrands).catch(() => {})
  }, [])

  const resetFilters = () => {
    setQ(''); setCategoryId(''); setBrandId(''); setStatus(''); setInStockOnly(false); setSort('newest'); setPage(0)
  }

  const handleDelete = async (id: number, name: string) => {
    if (!confirm(`Delete "${name}"? This cannot be undone.`)) return
    setDeletingId(id)
    try {
      await productService.deleteProduct(id)
      showToast('success', `Deleted "${name}"`)
      fetchProducts()
    } catch {
      showToast('error', `Failed to delete "${name}"`)
    } finally {
      setDeletingId(null)
    }
  }

  const products = data?.content ?? []
  const totalPages = data?.totalPages ?? 0

  return (
    <div className="min-h-screen bg-dark-900 text-white">
      {/* Toast */}
      {toast && (
        <motion.div
          initial={{ opacity: 0, y: -20 }}
          animate={{ opacity: 1, y: 0 }}
          className={`fixed left-1/2 top-6 z-50 -translate-x-1/2 rounded-xl border px-5 py-3 text-sm font-medium shadow-2xl backdrop-blur-xl ${
            toast.type === 'success'
              ? 'border-accent-emerald/30 bg-accent-emerald/10 text-accent-emerald'
              : 'border-red-500/30 bg-red-500/10 text-red-400'
          }`}
        >
          {toast.msg}
        </motion.div>
      )}

      <div className="mx-auto max-w-7xl px-4 py-8">
        {/* Header */}
        <div className="mb-8 flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-3xl font-bold gradient-text">Product Management</h1>
            <p className="mt-1 text-sm text-white/50">
              Welcome back, {user?.first_name} — managing {data?.totalElements ?? 0} products
            </p>
          </div>
          <button
            onClick={() => navigate('/admin/products/new')}
            className="btn-primary flex items-center gap-2 px-5 py-3"
          >
            <Plus size={18} /> Add Product
          </button>
        </div>

        {/* Search + filter bar */}
        <div className="mb-6 glass-card p-4">
          <div className="flex flex-wrap items-center gap-3">
            <div className="flex flex-1 items-center rounded-xl border border-white/10 bg-white/5">
              <Search size={18} className="ml-3 text-white/40" />
              <input
                value={q}
                onChange={(e) => { setQ(e.target.value); setPage(0) }}
                placeholder="Search by name or SKU..."
                className="w-full bg-transparent px-3 py-2.5 text-sm text-white placeholder:text-white/40 focus:outline-none"
              />
              {q && <button onClick={() => setQ('')} className="mr-2 text-white/40 hover:text-white"><X size={16} /></button>}
            </div>
            <select value={sort} onChange={(e) => { setSort(e.target.value); setPage(0) }}
              className="rounded-xl border border-white/10 bg-dark-800 px-3 py-2.5 text-sm text-white focus:outline-none">
              <option value="newest">Newest</option>
              <option value="price_asc">Price: Low to High</option>
              <option value="price_desc">Price: High to Low</option>
              <option value="name_asc">Name: A–Z</option>
              <option value="name_desc">Name: Z–A</option>
              <option value="discount_desc">Biggest Discount</option>
            </select>
            <button onClick={() => setShowFilters((s) => !s)}
              className="flex items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-4 py-2.5 text-sm text-white transition hover:bg-white/10">
              <Filter size={16} /> Filters
            </button>
          </div>

          {showFilters && (
            <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }}
              className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
              <select value={categoryId} onChange={(e) => { setCategoryId(e.target.value ? Number(e.target.value) : ''); setPage(0) }}
                className="rounded-xl border border-white/10 bg-dark-800 px-3 py-2.5 text-sm text-white focus:outline-none">
                <option value="">All categories</option>
                {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
              <select value={brandId} onChange={(e) => { setBrandId(e.target.value ? Number(e.target.value) : ''); setPage(0) }}
                className="rounded-xl border border-white/10 bg-dark-800 px-3 py-2.5 text-sm text-white focus:outline-none">
                <option value="">All brands</option>
                {brands.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
              </select>
              <select value={status} onChange={(e) => { setStatus(e.target.value as ProductStatus | ''); setPage(0) }}
                className="rounded-xl border border-white/10 bg-dark-800 px-3 py-2.5 text-sm text-white focus:outline-none">
                <option value="">All statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="OUT_OF_STOCK">Out of stock</option>
                <option value="DISCONTINUED">Discontinued</option>
              </select>
              <label className="flex items-center gap-2 rounded-xl border border-white/10 bg-dark-800 px-3 py-2.5 text-sm text-white">
                <input type="checkbox" checked={inStockOnly} onChange={(e) => { setInStockOnly(e.target.checked); setPage(0) }}
                  className="h-4 w-4 rounded border-white/20 bg-white/5 accent-brand-500" />
                In stock only
              </label>
              <button onClick={resetFilters}
                className="flex items-center justify-center gap-1 rounded-xl border border-white/10 bg-white/5 px-3 py-2.5 text-sm text-white/60 transition hover:bg-white/10">
                <X size={14} /> Reset
              </button>
            </motion.div>
          )}
        </div>

        {/* Table / states */}
        {loading ? (
          <div className="space-y-3">
            {Array.from({ length: 6 }).map((_, i) => (
              <div key={i} className="h-16 animate-pulse rounded-xl bg-white/5" />
            ))}
          </div>
        ) : error ? (
          <div className="glass-card flex flex-col items-center gap-3 py-16 text-center">
            <AlertCircle className="h-12 w-12 text-accent-pink" />
            <p className="text-white/70">{error}</p>
            <button onClick={fetchProducts} className="btn-primary px-5 py-2.5">Retry</button>
          </div>
        ) : products.length === 0 ? (
          <div className="glass-card flex flex-col items-center gap-3 py-16 text-center">
            <Package className="h-12 w-12 text-white/30" />
            <p className="text-lg font-medium text-white">No products found</p>
            <p className="text-sm text-white/50">Try adjusting filters or add a new product.</p>
            <button onClick={() => navigate('/admin/products/new')} className="btn-primary mt-2 px-5 py-2.5">
              <Plus size={16} className="mr-1 inline" /> Add Product
            </button>
          </div>
        ) : (
          <div className="overflow-hidden rounded-2xl border border-white/10 bg-dark-800/60 backdrop-blur-xl">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-white/10 text-xs uppercase tracking-wide text-white/40">
                  <tr>
                    <th className="px-4 py-3">Product</th>
                    <th className="px-4 py-3">SKU</th>
                    <th className="px-4 py-3">Price</th>
                    <th className="px-4 py-3">Stock</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-white/5">
                  {products.map((p, i) => (
                    <motion.tr key={p.id}
                      initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: i * 0.03 }}
                      className="group transition hover:bg-white/5">
                      <td className="px-4 py-3">
                        <div className="flex items-center gap-3">
                          <div className="flex h-11 w-11 shrink-0 items-center justify-center overflow-hidden rounded-lg bg-white/5">
                            {p.primaryImageUrl
                              ? <img src={p.primaryImageUrl} alt={p.name} className="h-full w-full object-cover" />
                              : <Package size={18} className="text-white/30" />}
                          </div>
                          <div className="min-w-0">
                            <div className="truncate font-medium text-white">{p.name}</div>
                            <div className="flex items-center gap-1 text-xs text-white/40">
                              {p.isFeatured && <Star size={11} className="fill-amber-400 text-amber-400" />}
                              {p.discountPercentage > 0 && <span className="text-accent-pink">-{p.discountPercentage}%</span>}
                            </div>
                          </div>
                        </div>
                      </td>
                      <td className="px-4 py-3 font-mono text-xs text-white/60">{p.sku}</td>
                      <td className="px-4 py-3">
                        <span className="font-semibold">${p.price.toFixed(2)}</span>
                        {p.comparePrice && p.comparePrice > p.price && (
                          <span className="ml-1 text-xs text-white/40 line-through">${p.comparePrice.toFixed(2)}</span>
                        )}
                      </td>
                      <td className="px-4 py-3 text-white/70">{p.stockQuantity}</td>
                      <td className="px-4 py-3">
                        <span className={`inline-flex rounded-full border px-2.5 py-0.5 text-xs font-medium ${STATUS_STYLES[p.status]}`}>
                          {p.status.replace('_', ' ')}
                        </span>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex justify-end gap-2">
                          <button onClick={() => navigate(`/admin/products/${p.id}/edit`)}
                            className="rounded-lg border border-white/10 bg-white/5 p-2 text-white/70 transition hover:bg-brand-500/20 hover:text-brand-400"
                            title="Edit">
                            <Pencil size={15} />
                          </button>
                          <button onClick={() => handleDelete(p.id, p.name)} disabled={deletingId === p.id}
                            className="rounded-lg border border-white/10 bg-white/5 p-2 text-white/70 transition hover:bg-red-500/20 hover:text-red-400 disabled:opacity-40"
                            title="Delete">
                            {deletingId === p.id
                              ? <div className="h-3.5 w-3.5 animate-spin rounded-full border-2 border-white/20 border-t-white" />
                              : <Trash2 size={15} />}
                          </button>
                        </div>
                      </td>
                    </motion.tr>
                  ))}
                </tbody>
              </table>
            </div>

            {/* Pagination */}
            <div className="flex items-center justify-between border-t border-white/10 px-4 py-3 text-sm">
              <span className="text-white/50">
                Page {(data?.pageNumber ?? 0) + 1} of {Math.max(totalPages, 1)} · {data?.totalElements ?? 0} items
              </span>
              <div className="flex gap-2">
                <button onClick={() => setPage((p) => Math.max(0, p - 1))} disabled={!data?.hasPrevious}
                  className="flex items-center gap-1 rounded-lg border border-white/10 bg-white/5 px-3 py-1.5 text-white/70 transition hover:bg-white/10 disabled:opacity-30">
                  <ChevronLeft size={16} /> Prev
                </button>
                <button onClick={() => setPage((p) => p + 1)} disabled={!data?.hasNext}
                  className="flex items-center gap-1 rounded-lg border border-white/10 bg-white/5 px-3 py-1.5 text-white/70 transition hover:bg-white/10 disabled:opacity-30">
                  Next <ChevronRight size={16} />
                </button>
              </div>
            </div>
          </div>
        )}

        <div className="mt-6">
          <Link to="/" className="text-sm text-white/50 transition hover:text-white">← Back to store</Link>
        </div>
      </div>
    </div>
  )
}
