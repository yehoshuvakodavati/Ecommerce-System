import { useEffect, useState } from 'react'
import { useSearchParams, Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Star, SlidersHorizontal, X, ChevronLeft, ChevronRight, Package, Sparkles, Zap } from 'lucide-react'
import { productService, type ProductSearchParams } from '../services/productService'
import type { Category, PageResponse, ProductSummary } from '../types/product'
import Navbar from '../components/Navbar'

const SORT_OPTIONS = [
  { value: 'newest', label: 'Newest Arrivals' },
  { value: 'price_asc', label: 'Price: Low to High' },
  { value: 'price_desc', label: 'Price: High to Low' },
  { value: 'name_asc', label: 'Name: A to Z' },
  { value: 'name_desc', label: 'Name: Z to A' },
  { value: 'discount_desc', label: 'Biggest Discount' },
]

export default function ProductListPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const [products, setProducts] = useState<ProductSummary[]>([])
  const [page, setPage] = useState<PageResponse<ProductSummary> | null>(null)
  const [featured, setFeatured] = useState<ProductSummary[]>([])
  const [latest, setLatest] = useState<ProductSummary[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [showFilters, setShowFilters] = useState(false)

  const q = searchParams.get('q') || ''
  const categoryId = searchParams.get('categoryId')
  const minPrice = searchParams.get('minPrice')
  const maxPrice = searchParams.get('maxPrice')
  const inStock = searchParams.get('inStock') === '1'
  const sort = searchParams.get('sort') || 'newest'
  const pageNum = Number(searchParams.get('page') || '0')

  const isFiltering = !!(q || categoryId || minPrice || maxPrice || inStock)

  useEffect(() => {
    productService.getCategories().then(setCategories).catch(() => {})
    // Featured + latest rails only on the unfiltered home view.
    if (!isFiltering) {
      productService.getFeatured().then(setFeatured).catch(() => {})
      productService.getLatest().then(setLatest).catch(() => {})
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isFiltering])

  useEffect(() => {
    setLoading(true)
    setError(null)
    const params: ProductSearchParams = {
      q: q || undefined,
      categoryId: categoryId ? Number(categoryId) : undefined,
      minPrice: minPrice ? Number(minPrice) : undefined,
      maxPrice: maxPrice ? Number(maxPrice) : undefined,
      inStockOnly: inStock || undefined,
      sort,
      page: pageNum,
      size: 24,
    }
    productService
      .listProducts(params)
      .then((res) => { setProducts(res.content); setPage(res) })
      .catch((e) => setError(e.response?.data?.message || 'Failed to load products. Is product-service running?'))
      .finally(() => setLoading(false))
  }, [q, categoryId, minPrice, maxPrice, inStock, sort, pageNum])

  const update = (key: string, value: string | null) => {
    const next = new URLSearchParams(searchParams)
    if (value == null || value === '') next.delete(key)
    else next.set(key, value)
    next.delete('page')
    setSearchParams(next)
  }

  const clearFilters = () => setSearchParams({})

  return (
    <div className="min-h-screen bg-dark-900 text-white">
      <Navbar />

      <div className="mx-auto flex max-w-7xl gap-6 px-4 py-6">
        {/* Category sidebar (desktop) */}
        <aside className="hidden w-56 shrink-0 lg:block">
          <div className="sticky top-20 space-y-6">
            <div className="glass-card p-4">
              <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold text-white">
                <SlidersHorizontal size={15} /> Categories
              </h3>
              <div className="space-y-1">
                <button onClick={() => update('categoryId', null)}
                  className={`block w-full rounded-lg px-3 py-2 text-left text-sm transition ${
                    !categoryId ? 'bg-brand-500/20 text-brand-300' : 'text-white/60 hover:bg-white/5 hover:text-white'
                  }`}>
                  All products
                </button>
                {categories.map((cat) => (
                  <button key={cat.id} onClick={() => update('categoryId', String(cat.id))}
                    className={`block w-full rounded-lg px-3 py-2 text-left text-sm transition ${
                      categoryId === String(cat.id) ? 'bg-brand-500/20 text-brand-300' : 'text-white/60 hover:bg-white/5 hover:text-white'
                    }`}>
                    {cat.name}
                  </button>
                ))}
              </div>
            </div>

            <div className="glass-card p-4">
              <h3 className="mb-3 text-sm font-semibold text-white">Price range</h3>
              <div className="space-y-2">
                <input type="number" placeholder="Min" value={minPrice ?? ''} min="0"
                  onChange={(e) => update('minPrice', e.target.value)}
                  className="w-full rounded-lg border border-white/10 bg-white/5 px-3 py-2 text-sm text-white placeholder:text-white/30 focus:outline-none" />
                <input type="number" placeholder="Max" value={maxPrice ?? ''} min="0"
                  onChange={(e) => update('maxPrice', e.target.value)}
                  className="w-full rounded-lg border border-white/10 bg-white/5 px-3 py-2 text-sm text-white placeholder:text-white/30 focus:outline-none" />
              </div>
              <label className="mt-3 flex items-center gap-2 text-sm text-white/70">
                <input type="checkbox" checked={inStock} onChange={(e) => update('inStock', e.target.checked ? '1' : null)}
                  className="h-4 w-4 rounded border-white/20 bg-white/5 accent-brand-500" />
                In stock only
              </label>
              {isFiltering && (
                <button onClick={clearFilters} className="mt-3 flex items-center gap-1 text-xs text-accent-pink hover:underline">
                  <X size={12} /> Clear filters
                </button>
              )}
            </div>
          </div>
        </aside>

        {/* Main content */}
        <div className="min-w-0 flex-1">
          {/* Mobile filter toggle */}
          <div className="mb-4 flex items-center justify-between lg:hidden">
            <button onClick={() => setShowFilters((s) => !s)}
              className="flex items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-white">
              <SlidersHorizontal size={16} /> Filters
            </button>
            <select value={sort} onChange={(e) => update('sort', e.target.value)}
              className="rounded-lg border border-white/10 bg-white/5 px-3 py-2 text-sm text-white focus:outline-none">
              {SORT_OPTIONS.map((o) => <option key={o.value} value={o.value} className="bg-dark-800">{o.label}</option>)}
            </select>
          </div>

          {showFilters && (
            <div className="mb-4 grid grid-cols-2 gap-3 lg:hidden">
              <select value={categoryId ?? ''} onChange={(e) => update('categoryId', e.target.value || null)}
                className="rounded-lg border border-white/10 bg-dark-800 px-3 py-2 text-sm text-white">
                <option value="">All categories</option>
                {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
              <label className="flex items-center gap-2 rounded-lg border border-white/10 bg-dark-800 px-3 py-2 text-sm text-white">
                <input type="checkbox" checked={inStock} onChange={(e) => update('inStock', e.target.checked ? '1' : null)}
                  className="h-4 w-4 accent-brand-500" /> In stock
              </label>
            </div>
          )}

          {/* Featured + Latest rails (only on unfiltered home) */}
          {!isFiltering && !loading && (
            <div className="mb-10 space-y-10">
              {featured.length > 0 && (
                <Rail title="Featured" icon={<Sparkles size={16} className="text-amber-400" />} items={featured.slice(0, 6)} />
              )}
              {latest.length > 0 && (
                <Rail title="New arrivals" icon={<Zap size={16} className="text-accent-cyan" />} items={latest.slice(0, 6)} />
              )}
            </div>
          )}

          {/* Grid header */}
          <div className="mb-4 hidden items-center justify-between lg:flex">
            <h1 className="text-lg font-semibold text-white/90">
              {q ? <>Results for <span className="text-brand-400">"{q}"</span></>
                : categoryId ? categories.find((c) => String(c.id) === categoryId)?.name ?? 'Products'
                : isFiltering ? 'Filtered results' : 'All products'}
              {page && <span className="ml-2 text-sm font-normal text-white/50">({page.totalElements})</span>}
            </h1>
            <select value={sort} onChange={(e) => update('sort', e.target.value)}
              className="rounded-lg border border-white/10 bg-white/5 px-3 py-2 text-sm text-white focus:outline-none">
              {SORT_OPTIONS.map((o) => <option key={o.value} value={o.value} className="bg-dark-800">{o.label}</option>)}
            </select>
          </div>

          {error && (
            <div className="mb-4 rounded-xl border border-red-500/30 bg-red-500/10 p-4 text-sm text-red-300">{error}</div>
          )}

          {loading ? (
            <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4">
              {Array.from({ length: 8 }).map((_, i) => (
                <div key={i} className="aspect-[3/4] animate-pulse rounded-xl bg-white/5" />
              ))}
            </div>
          ) : products.length === 0 ? (
            <div className="glass-card flex flex-col items-center gap-3 py-16 text-center">
              <Package className="h-12 w-12 text-white/30" />
              <p className="text-lg font-medium text-white">No products found</p>
              <p className="text-sm text-white/50">Try adjusting your search or filters.</p>
              {isFiltering && <button onClick={clearFilters} className="btn-primary mt-2 px-5 py-2">Clear filters</button>}
            </div>
          ) : (
            <>
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4">
                {products.map((p, i) => <ProductCard key={p.id} product={p} delay={i * 0.03} />)}
              </div>

              {/* Pagination */}
              {page && page.totalPages > 1 && (
                <div className="mt-8 flex items-center justify-center gap-2">
                  <button onClick={() => update('page', String(pageNum - 1))} disabled={!page.hasPrevious}
                    className="flex items-center gap-1 rounded-lg border border-white/10 bg-white/5 px-3 py-2 text-sm text-white/70 transition hover:bg-white/10 disabled:opacity-30">
                    <ChevronLeft size={16} /> Prev
                  </button>
                  <span className="px-3 text-sm text-white/60">
                    Page {page.pageNumber + 1} of {page.totalPages}
                  </span>
                  <button onClick={() => update('page', String(pageNum + 1))} disabled={!page.hasNext}
                    className="flex items-center gap-1 rounded-lg border border-white/10 bg-white/5 px-3 py-2 text-sm text-white/70 transition hover:bg-white/10 disabled:opacity-30">
                    Next <ChevronRight size={16} />
                  </button>
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  )
}

/** Horizontal product rail for featured/latest sections. */
function Rail({ title, icon, items }: { title: string; icon: React.ReactNode; items: ProductSummary[] }) {
  return (
    <section>
      <h2 className="mb-4 flex items-center gap-2 text-xl font-bold text-white">{icon} {title}</h2>
      <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-6">
        {items.map((p, i) => <ProductCard key={p.id} product={p} delay={i * 0.04} />)}
      </div>
    </section>
  )
}

/** Reusable product card with discount + out-of-stock badges. */
function ProductCard({ product: p, delay = 0 }: { product: ProductSummary; delay?: number }) {
  const outOfStock = p.status === 'OUT_OF_STOCK' || p.status === 'DISCONTINUED' || p.stockQuantity <= 0
  return (
    <motion.div initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ delay, duration: 0.3 }}>
      <Link to={`/products/${p.slug}`}
        className="group block overflow-hidden rounded-2xl border border-white/10 bg-white/5 transition hover:border-brand-400/40 hover:bg-white/10">
        <div className="relative aspect-square overflow-hidden bg-dark-800">
          {p.primaryImageUrl ? (
            <img src={p.primaryImageUrl} alt={p.name} loading="lazy"
              className="h-full w-full object-cover transition duration-500 group-hover:scale-105" />
          ) : (
            <div className="flex h-full items-center justify-center text-white/20"><Package size={28} /></div>
          )}
          {/* Badges */}
          <div className="absolute left-2 top-2 flex flex-col gap-1">
            {p.isFeatured && (
              <span className="flex items-center gap-1 rounded-full bg-amber-500/90 px-2 py-0.5 text-xs font-semibold text-black">
                <Star size={10} className="fill-black" /> Featured
              </span>
            )}
            {p.discountPercentage > 0 && (
              <span className="rounded-full bg-accent-pink/90 px-2 py-0.5 text-xs font-semibold text-white">
                -{p.discountPercentage}%
              </span>
            )}
          </div>
          {outOfStock && (
            <div className="absolute inset-0 flex items-center justify-center bg-black/50">
              <span className="rounded-full bg-white/10 px-3 py-1 text-xs font-medium text-white">
                {p.status === 'DISCONTINUED' ? 'Discontinued' : 'Out of stock'}
              </span>
            </div>
          )}
        </div>
        <div className="p-3">
          <h3 className="line-clamp-2 min-h-[2.5rem] text-sm text-white/90 transition group-hover:text-brand-300">{p.name}</h3>
          <div className="mt-2 flex items-baseline gap-2">
            <span className="text-base font-semibold text-white">${p.price.toFixed(2)}</span>
            {p.comparePrice && p.comparePrice > p.price && (
              <span className="text-xs text-white/40 line-through">${p.comparePrice.toFixed(2)}</span>
            )}
          </div>
          {p.avgRating != null && p.avgRating > 0 && (
            <div className="mt-1 flex items-center gap-1 text-xs text-amber-400">
              <Star size={11} className="fill-amber-400" /> {p.avgRating.toFixed(1)}
              <span className="text-white/40">({p.reviewCount ?? 0})</span>
            </div>
          )}
        </div>
      </Link>
    </motion.div>
  )
}
