import { useEffect, useState } from 'react'
import { useParams, Link } from 'react-router-dom'
import { ArrowLeft, ShoppingCart, Check } from 'lucide-react'
import { productService } from '../services/productService'
import { cartService } from '../services/cartService'
import { useCartStore } from '../store/cartStore'
import type { Product } from '../types/product'
import Navbar from '../components/Navbar'

export default function ProductDetailPage() {
  const { slug } = useParams<{ slug: string }>()
  const [product, setProduct] = useState<Product | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [activeImage, setActiveImage] = useState<string | null>(null)
  const [adding, setAdding] = useState(false)
  const [added, setAdded] = useState(false)
  const { setCart } = useCartStore()

  useEffect(() => {
    if (!slug) return
    setLoading(true)
    setError(null)
    productService
      .getBySlug(slug)
      .then((p) => {
        setProduct(p)
        setActiveImage(p.images.find((i) => i.isPrimary)?.url || p.images[0]?.url || null)
      })
      .catch((e) => setError(e.response?.data?.message || 'Failed to load product'))
      .finally(() => setLoading(false))
  }, [slug])

  const handleAddToCart = async () => {
    if (!product) return
    setAdding(true)
    try {
      const updated = await cartService.addItem({
        productId: product.id,
        variantId: product.variants[0]?.id ?? null,
        sku: product.sku,
        productName: product.name,
        productImage: product.images.find((i) => i.isPrimary)?.url ?? product.images[0]?.url ?? null,
        quantity: 1,
        unitPrice: product.price,
      })
      setCart(updated)
      setAdded(true)
      setTimeout(() => setAdded(false), 2000)
    } catch (e) {
      setError((e as Error).message || 'Failed to add to cart')
    } finally {
      setAdding(false)
    }
  }

  if (loading) {
    return (
      <div className="min-h-screen bg-dark-900 text-white">
        <Navbar />
        <div className="mx-auto max-w-7xl px-4 py-12">
          <div className="grid gap-8 md:grid-cols-2">
            <div className="aspect-square animate-pulse rounded-xl bg-white/5" />
            <div className="space-y-4">
              <div className="h-8 w-3/4 animate-pulse rounded bg-white/5" />
              <div className="h-6 w-1/4 animate-pulse rounded bg-white/5" />
              <div className="h-24 animate-pulse rounded bg-white/5" />
            </div>
          </div>
        </div>
      </div>
    )
  }

  if (error || !product) {
    return (
      <div className="min-h-screen bg-dark-900 text-white">
        <Navbar />
        <div className="mx-auto max-w-7xl px-4 py-12">
          <div className="rounded-xl bg-red-500/10 p-6 text-red-300">{error || 'Product not found'}</div>
          <Link to="/" className="mt-4 inline-block text-brand-300 hover:underline">
            ← Back to products
          </Link>
        </div>
      </div>
    )
  }

  return (
    <div className="min-h-screen bg-dark-900 text-white">
      <Navbar />
      <div className="mx-auto max-w-7xl px-4 py-6">
        <Link to="/" className="mb-4 inline-flex items-center gap-2 text-sm text-white/60 hover:text-white">
          <ArrowLeft size={16} /> Back to products
        </Link>

        <div className="grid gap-8 md:grid-cols-2">
          {/* Images */}
          <div>
            <div className="aspect-square overflow-hidden rounded-xl border border-white/10 bg-dark-800">
              {activeImage ? (
                <img src={activeImage} alt={product.name} className="h-full w-full object-cover" />
              ) : (
                <div className="flex h-full items-center justify-center text-white/20">No image available</div>
              )}
            </div>
            {product.images.length > 1 && (
              <div className="mt-3 flex gap-2 overflow-x-auto">
                {product.images
                  .slice()
                  .sort((a, b) => a.sortOrder - b.sortOrder)
                  .map((img) => (
                    <button
                      key={img.id}
                      onClick={() => setActiveImage(img.url)}
                      className={`h-20 w-20 flex-shrink-0 overflow-hidden rounded-lg border-2 transition ${
                        activeImage === img.url ? 'border-brand-400' : 'border-white/10 hover:border-white/30'
                      }`}
                    >
                      <img src={img.url} alt={img.altText || product.name} className="h-full w-full object-cover" />
                    </button>
                  ))}
              </div>
            )}
          </div>

          {/* Details */}
          <div>
            {product.brandName && (
              <div className="mb-2 text-sm text-white/50">{product.brandName}</div>
            )}
            <h1 className="text-2xl font-bold text-white">{product.name}</h1>

            <div className="mt-3 flex items-center gap-3">
              {product.avgRating != null && product.avgRating > 0 && (
                <span className="text-yellow-400">
                  {'★'.repeat(Math.round(product.avgRating))} {product.avgRating.toFixed(1)}
                </span>
              )}
              <span className="text-sm text-white/50">{product.reviewCount ?? 0} reviews</span>
            </div>

            <div className="mt-4 flex items-baseline gap-3">
              <span className="text-3xl font-bold text-white">${product.price.toFixed(2)}</span>
              {product.comparePrice && product.comparePrice > product.price && (
                <>
                  <span className="text-lg text-white/40 line-through">
                    ${product.comparePrice.toFixed(2)}
                  </span>
                  <span className="rounded bg-green-500/20 px-2 py-0.5 text-xs text-green-300">
                    Save ${(product.comparePrice - product.price).toFixed(2)}
                  </span>
                </>
              )}
            </div>

            {product.shortDescription && (
              <p className="mt-4 text-white/70">{product.shortDescription}</p>
            )}

            {/* Variants */}
            {product.variants.length > 0 && (
              <div className="mt-6">
                <h3 className="text-sm font-semibold text-white/80">Variants</h3>
                <div className="mt-2 flex flex-wrap gap-2">
                  {product.variants.filter((v) => v.isActive).map((v) => (
                    <span
                      key={v.id}
                      className="rounded-lg border border-white/10 bg-white/5 px-3 py-1.5 text-sm text-white/80"
                    >
                      {v.name || v.sku}
                      {v.priceAdjustment && v.priceAdjustment > 0 && (
                        <span className="ml-1 text-white/50">+${v.priceAdjustment.toFixed(2)}</span>
                      )}
                    </span>
                  ))}
                </div>
              </div>
            )}

            {/* Attributes */}
            {product.attributes.length > 0 && (
              <div className="mt-6">
                <h3 className="text-sm font-semibold text-white/80">Specifications</h3>
                <dl className="mt-2 divide-y divide-white/5 rounded-lg border border-white/10">
                  {product.attributes.map((a) => (
                    <div key={a.id} className="flex justify-between px-3 py-2 text-sm">
                      <dt className="text-white/50">{a.name}</dt>
                      <dd className="text-white/80">{a.value}</dd>
                    </div>
                  ))}
                </dl>
              </div>
            )}

            {/* Actions */}
            <div className="mt-8 flex gap-3">
              <button
                onClick={handleAddToCart}
                disabled={adding}
                className="btn-primary flex flex-1 items-center justify-center gap-2 px-6 py-3 disabled:opacity-60"
              >
                <ShoppingCart size={18} />
                {adding ? 'Adding...' : added ? 'Added!' : 'Add to Cart'}
              </button>
              <Link
                to="/cart"
                className="flex items-center justify-center gap-2 rounded-xl border border-white/10 bg-white/5 px-6 py-3 text-white transition hover:bg-white/10"
              >
                <Check size={18} />
                Buy Now
              </Link>
            </div>
            {added && (
              <p className="mt-2 text-sm text-green-300">
                Added to cart.{' '}
                <Link to="/cart" className="underline">View cart</Link>
              </p>
            )}

            <p className="mt-4 text-xs text-white/40">
              SKU: {product.sku}
            </p>
          </div>
        </div>

        {/* Description */}
        {product.description && (
          <div className="mt-12">
            <h2 className="text-xl font-semibold text-white">Product description</h2>
            <p className="mt-3 whitespace-pre-line text-white/70">{product.description}</p>
          </div>
        )}
      </div>
    </div>
  )
}
