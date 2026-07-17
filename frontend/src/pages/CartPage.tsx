import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowLeft, Minus, Plus, Trash2, ShoppingCart } from 'lucide-react'
import { cartService } from '../services/cartService'
import { useCartStore } from '../store/cartStore'
import Navbar from '../components/Navbar'

export default function CartPage() {
  const navigate = useNavigate()
  const { cart, setCart } = useCartStore()
  const [loading, setLoading] = useState(true)
  const [updating, setUpdating] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    cartService
      .getCart()
      .then(setCart)
      .catch((e: unknown) => setError(extractMessage(e, 'Failed to load cart')))
      .finally(() => setLoading(false))
  }, [setCart])

  const updateQty = async (itemId: number, delta: number, currentQty: number) => {
    setUpdating(itemId)
    try {
      const updated = await cartService.updateItem(itemId, Math.max(0, currentQty + delta))
      setCart(updated)
    } catch (e: unknown) {
      setError(extractMessage(e, 'Failed to update item'))
    } finally {
      setUpdating(null)
    }
  }

  const removeItem = async (itemId: number) => {
    setUpdating(itemId)
    try {
      const updated = await cartService.removeItem(itemId)
      setCart(updated)
    } catch (e: unknown) {
      setError(extractMessage(e, 'Failed to remove item'))
    } finally {
      setUpdating(null)
    }
  }

  const proceedToCheckout = () => {
    if (!cart || cart.items.length === 0) return
    navigate('/checkout')
  }

  return (
    <div className="min-h-screen bg-dark-900 text-white">
      <Navbar />
      <div className="mx-auto max-w-5xl px-4 py-6">
        <Link to="/" className="mb-4 inline-flex items-center gap-2 text-sm text-white/60 hover:text-white">
          <ArrowLeft size={16} /> Continue shopping
        </Link>
        <h1 className="mb-6 text-2xl font-bold">Your Cart</h1>

        {error && <div className="mb-4 rounded-lg bg-red-500/10 p-4 text-red-300">{error}</div>}

        {loading ? (
          <div className="space-y-3">
            {Array.from({ length: 3 }).map((_, i) => (
              <div key={i} className="h-24 animate-pulse rounded-xl bg-white/5" />
            ))}
          </div>
        ) : !cart || cart.items.length === 0 ? (
          <div className="rounded-xl bg-white/5 p-12 text-center">
            <ShoppingCart className="mx-auto mb-4 text-white/20" size={48} />
            <p className="text-white/60">Your cart is empty.</p>
            <Link to="/" className="mt-4 inline-block text-brand-300 hover:underline">
              Browse products
            </Link>
          </div>
        ) : (
          <div className="grid gap-6 md:grid-cols-[1fr_320px]">
            {/* Items */}
            <div className="space-y-3">
              {cart.items.map((item) => (
                <div
                  key={item.id}
                  className="flex gap-4 rounded-xl border border-white/10 bg-white/5 p-3"
                >
                  <div className="h-20 w-20 flex-shrink-0 overflow-hidden rounded-lg bg-dark-800">
                    {item.productImage ? (
                      <img src={item.productImage} alt={item.productName} className="h-full w-full object-cover" />
                    ) : (
                      <div className="flex h-full items-center justify-center text-xs text-white/20">No image</div>
                    )}
                  </div>
                  <div className="flex flex-1 flex-col">
                    <Link
                      to={`/products/${encodeURIComponent(item.sku)}`}
                      className="text-sm font-medium text-white/90 hover:text-brand-300"
                    >
                      {item.productName}
                    </Link>
                    <div className="mt-1 text-xs text-white/50">SKU: {item.sku}</div>
                    <div className="mt-auto flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <button
                          onClick={() => updateQty(item.id, -1, item.quantity)}
                          disabled={updating === item.id}
                          className="flex h-7 w-7 items-center justify-center rounded-lg border border-white/10 bg-white/5 hover:bg-white/10 disabled:opacity-50"
                        >
                          <Minus size={14} />
                        </button>
                        <span className="w-8 text-center text-sm">{item.quantity}</span>
                        <button
                          onClick={() => updateQty(item.id, 1, item.quantity)}
                          disabled={updating === item.id}
                          className="flex h-7 w-7 items-center justify-center rounded-lg border border-white/10 bg-white/5 hover:bg-white/10 disabled:opacity-50"
                        >
                          <Plus size={14} />
                        </button>
                      </div>
                      <div className="flex items-center gap-3">
                        <span className="text-sm font-semibold">${item.totalPrice.toFixed(2)}</span>
                        <button
                          onClick={() => removeItem(item.id)}
                          disabled={updating === item.id}
                          className="text-white/40 transition hover:text-red-400 disabled:opacity-50"
                          aria-label="Remove"
                        >
                          <Trash2 size={16} />
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              ))}
            </div>

            {/* Summary */}
            <div className="h-fit rounded-xl border border-white/10 bg-white/5 p-5">
              <h2 className="mb-4 text-lg font-semibold">Order Summary</h2>
              <dl className="space-y-2 text-sm">
                <div className="flex justify-between">
                  <dt className="text-white/60">Subtotal</dt>
                  <dd>${cart.subtotal.toFixed(2)}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-white/60">Tax (8%)</dt>
                  <dd>${cart.taxTotal.toFixed(2)}</dd>
                </div>
                {cart.discountTotal > 0 && (
                  <div className="flex justify-between text-green-300">
                    <dt>Discount</dt>
                    <dd>-${cart.discountTotal.toFixed(2)}</dd>
                  </div>
                )}
                <div className="mt-3 flex justify-between border-t border-white/10 pt-3 text-base font-semibold">
                  <dt>Total</dt>
                  <dd>${cart.grandTotal.toFixed(2)}</dd>
                </div>
              </dl>
              <button
                onClick={proceedToCheckout}
                className="btn-primary mt-5 w-full px-6 py-3"
              >
                Proceed to Checkout
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}

function extractMessage(e: unknown, fallback: string): string {
  const any = e as { response?: { data?: { message?: string } }; message?: string }
  return any?.response?.data?.message || any?.message || fallback
}
