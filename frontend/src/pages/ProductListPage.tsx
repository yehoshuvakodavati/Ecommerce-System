import { useEffect, useState } from 'react'
import { useSearchParams, Link } from 'react-router-dom'
import { productService, type ProductSearchParams } from '../services/productService'
import type { Category, PageResponse, ProductSummary } from '../types/product'
import Navbar from '../components/Navbar'

const SORT_OPTIONS = [
  { value: 'newest', label: 'Newest Arrivals' },
  { value: 'price_asc', label: 'Price: Low to High' },
  { value: 'price_desc', label: 'Price: High to Low' },
  { value: 'name_asc', label: 'Name: A to Z' },
  { value: 'name_desc', label: 'Name: Z to A' },
]

export default function ProductListPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const [products, setProducts] = useState<ProductSummary[]>([])
  const [page, setPage] = useState<PageResponse<ProductSummary> | null>(null)
  const [categories, setCategories] = useState<Category[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const q = searchParams.get('q') || ''
  const categoryId = searchParams.get('categoryId')
  const sort = searchParams.get('sort') || 'newest'

  useEffect(() => {
    productService.getCategories().then(setCategories).catch(() => {})
  }, [])

  useEffect(() => {
    setLoading(true)
    setError(null)
    const params: ProductSearchParams = {
      q: q || undefined,
      categoryId: categoryId ? Number(categoryId) : undefined,
      sort,
      page: 0,
      size: 24,
    }
    productService
      .listProducts(params)
      .then((res) => {
        setProducts(res.content)
        setPage(res)
      })
      .catch((e) => setError(e.response?.data?.message || 'Failed to load products'))
      .finally(() => setLoading(false))
  }, [q, categoryId, sort])

  const updateSort = (value: string) => {
    const next = new URLSearchParams(searchParams)
    next.set('sort', value)
    setSearchParams(next)
  }

  const selectCategory = (id: number | null) => {
    const next = new URLSearchParams(searchParams)
    if (id == null) next.delete('categoryId')
    else next.set('categoryId', String(id))
    setSearchParams(next)
  }

  return (
    <div className="min-h-screen bg-dark-900 text-white">
      <Navbar />

      <div className="mx-auto max-w-7xl px-4 py-6">
        {/* Category strip */}
        <div className="mb-6 flex flex-wrap gap-2">
          <button
            onClick={() => selectCategory(null)}
            className={`rounded-full px-4 py-1.5 text-sm transition ${
              !categoryId ? 'bg-brand-600 text-white' : 'bg-white/5 text-white/70 hover:bg-white/10'
            }`}
          >
            All
          </button>
          {categories.map((cat) => (
            <button
              key={cat.id}
              onClick={() => selectCategory(cat.id)}
              className={`rounded-full px-4 py-1.5 text-sm transition ${
                categoryId === String(cat.id)
                  ? 'bg-brand-600 text-white'
                  : 'bg-white/5 text-white/70 hover:bg-white/10'
              }`}
            >
              {cat.name}
            </button>
          ))}
        </div>

        <div className="mb-4 flex items-center justify-between">
          <h1 className="text-lg font-semibold text-white/90">
            {q ? `Results for "${q}"` : 'Featured products'}
            {page && <span className="ml-2 text-sm font-normal text-white/50">({page.totalElements} items)</span>}
          </h1>
          <select
            value={sort}
            onChange={(e) => updateSort(e.target.value)}
            className="rounded-lg border border-white/10 bg-white/5 px-3 py-2 text-sm text-white focus:border-brand-400/50 focus:outline-none"
          >
            {SORT_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value} className="bg-dark-800">
                {opt.label}
              </option>
            ))}
          </select>
        </div>

        {error && <div className="rounded-lg bg-red-500/10 p-4 text-red-300">{error}</div>}

        {loading ? (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
            {Array.from({ length: 12 }).map((_, i) => (
              <div key={i} className="aspect-[3/4] animate-pulse rounded-xl bg-white/5" />
            ))}
          </div>
        ) : products.length === 0 ? (
          <div className="rounded-xl bg-white/5 p-12 text-center text-white/60">
            No products found. Try a different search or category.
          </div>
        ) : (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
            {products.map((p) => (
              <Link
                key={p.id}
                to={`/products/${p.slug}`}
                className="group overflow-hidden rounded-xl border border-white/10 bg-white/5 transition hover:border-brand-400/40 hover:bg-white/10"
              >
                <div className="aspect-square overflow-hidden bg-dark-800">
                  {p.primaryImageUrl ? (
                    <img
                      src={p.primaryImageUrl}
                      alt={p.name}
                      loading="lazy"
                      className="h-full w-full object-cover transition group-hover:scale-105"
                    />
                  ) : (
                    <div className="flex h-full items-center justify-center text-white/20">No image</div>
                  )}
                </div>
                <div className="p-3">
                  <h3 className="line-clamp-2 text-sm text-white/90 group-hover:text-brand-300">{p.name}</h3>
                  <div className="mt-2 flex items-baseline gap-2">
                    <span className="text-base font-semibold text-white">${p.price.toFixed(2)}</span>
                    {p.comparePrice && p.comparePrice > p.price && (
                      <span className="text-xs text-white/40 line-through">${p.comparePrice.toFixed(2)}</span>
                    )}
                  </div>
                  {p.avgRating != null && p.avgRating > 0 && (
                    <div className="mt-1 text-xs text-yellow-400">
                      ★ {p.avgRating.toFixed(1)}{' '}
                      <span className="text-white/40">({p.reviewCount ?? 0})</span>
                    </div>
                  )}
                </div>
              </Link>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
