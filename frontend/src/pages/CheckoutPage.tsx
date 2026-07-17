import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowLeft, CheckCircle, Loader } from 'lucide-react'
import { cartService } from '../services/cartService'
import { useCartStore } from '../store/cartStore'
import type { AddressRequest, CheckoutResponse } from '../types/cart'
import Navbar from '../components/Navbar'

interface ShippingForm {
  recipientName: string
  streetAddress: string
  apartmentSuite?: string
  city: string
  stateProvince: string
  postalCode: string
  country: string
  phone?: string
}

export default function CheckoutPage() {
  const navigate = useNavigate()
  const { cart, setCart } = useCartStore()
  const { register, handleSubmit, formState: { errors } } = useForm<ShippingForm>({
    defaultValues: { country: 'US' },
  })
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [confirmation, setConfirmation] = useState<CheckoutResponse | null>(null)

  const onSubmit = async (data: ShippingForm) => {
    if (!cart || cart.items.length === 0) {
      setError('Your cart is empty')
      return
    }
    setSubmitting(true)
    setError(null)
    const shippingAddress: AddressRequest = {
      recipientName: data.recipientName,
      streetAddress: data.streetAddress,
      apartmentSuite: data.apartmentSuite,
      city: data.city,
      stateProvince: data.stateProvince,
      postalCode: data.postalCode,
      country: data.country,
      phone: data.phone,
    }
    try {
      const result = await cartService.checkout({
        shippingAddress,
        currency: cart.currency,
        paymentProvider: 'MOCK',
      })
      setConfirmation(result)
      // Clear the local cart store since the backend marked it CONVERTED
      setCart({ ...cart, status: 'CONVERTED', items: [] })
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setSubmitting(false)
    }
  }

  if (confirmation) {
    return (
      <div className="min-h-screen bg-dark-900 text-white">
        <Navbar />
        <div className="mx-auto max-w-lg px-4 py-16 text-center">
          <CheckCircle className="mx-auto mb-4 text-green-400" size={64} />
          <h1 className="mb-2 text-2xl font-bold">Order placed!</h1>
          <p className="mb-6 text-white/70">{confirmation.message}</p>
          <div className="rounded-xl border border-white/10 bg-white/5 p-6 text-left">
            <div className="flex justify-between text-sm">
              <span className="text-white/60">Order number</span>
              <span className="font-mono font-semibold">{confirmation.orderNumber}</span>
            </div>
            <div className="mt-2 flex justify-between text-sm">
              <span className="text-white/60">Total</span>
              <span className="font-semibold">${confirmation.grandTotal.toFixed(2)}</span>
            </div>
            <div className="mt-2 flex justify-between text-sm">
              <span className="text-white/60">Status</span>
              <span>{confirmation.status}</span>
            </div>
          </div>
          <div className="mt-6 flex justify-center gap-3">
            <Link to="/" className="rounded-xl border border-white/10 bg-white/5 px-5 py-2.5 text-sm transition hover:bg-white/10">
              Continue shopping
            </Link>
            <button
              onClick={() => navigate('/cart')}
              className="rounded-xl border border-white/10 bg-white/5 px-5 py-2.5 text-sm transition hover:bg-white/10"
            >
              View cart
            </button>
          </div>
          <p className="mt-4 text-xs text-white/40">
            Payment is being processed asynchronously. The order status will update as the saga completes.
          </p>
        </div>
      </div>
    )
  }

  if (!cart || cart.items.length === 0) {
    return (
      <div className="min-h-screen bg-dark-900 text-white">
        <Navbar />
        <div className="mx-auto max-w-lg px-4 py-16 text-center">
          <p className="mb-4 text-white/60">Your cart is empty.</p>
          <Link to="/" className="text-brand-300 hover:underline">Browse products</Link>
        </div>
      </div>
    )
  }

  return (
    <div className="min-h-screen bg-dark-900 text-white">
      <Navbar />
      <div className="mx-auto max-w-5xl px-4 py-6">
        <Link to="/cart" className="mb-4 inline-flex items-center gap-2 text-sm text-white/60 hover:text-white">
          <ArrowLeft size={16} /> Back to cart
        </Link>
        <h1 className="mb-6 text-2xl font-bold">Checkout</h1>

        <form onSubmit={handleSubmit(onSubmit)} className="grid gap-6 md:grid-cols-[1fr_320px]">
          {/* Shipping + payment */}
          <div className="space-y-6">
            <section className="rounded-xl border border-white/10 bg-white/5 p-5">
              <h2 className="mb-4 text-lg font-semibold">Shipping address</h2>
              <div className="grid gap-3 sm:grid-cols-2">
                <Field label="Full name" error={errors.recipientName?.message} className="sm:col-span-2">
                  <input {...register('recipientName', { required: 'Required' })} className="cf-input" />
                </Field>
                <Field label="Street address" error={errors.streetAddress?.message} className="sm:col-span-2">
                  <input {...register('streetAddress', { required: 'Required' })} className="cf-input" />
                </Field>
                <Field label="Apartment / Suite (optional)">
                  <input {...register('apartmentSuite')} className="cf-input" />
                </Field>
                <Field label="City" error={errors.city?.message}>
                  <input {...register('city', { required: 'Required' })} className="cf-input" />
                </Field>
                <Field label="State / Province" error={errors.stateProvince?.message}>
                  <input {...register('stateProvince', { required: 'Required' })} className="cf-input" />
                </Field>
                <Field label="Postal code" error={errors.postalCode?.message}>
                  <input {...register('postalCode', { required: 'Required' })} className="cf-input" />
                </Field>
                <Field label="Country">
                  <input {...register('country')} className="cf-input" />
                </Field>
                <Field label="Phone (optional)">
                  <input {...register('phone')} className="cf-input" />
                </Field>
              </div>
            </section>

            <section className="rounded-xl border border-white/10 bg-white/5 p-5">
              <h2 className="mb-2 text-lg font-semibold">Payment method</h2>
              <p className="mb-3 text-xs text-white/50">
                This is a portfolio mock — no real card is charged. A mock provider
                simulates authorization (90% success rate).
              </p>
              <div className="rounded-lg border border-white/10 bg-white/5 p-3 text-sm text-white/70">
                <div className="flex items-center gap-2">
                  <span className="rounded bg-brand-600/30 px-2 py-0.5 text-xs font-semibold text-brand-200">MOCK</span>
                  <span>Test card ending 4242</span>
                </div>
              </div>
            </section>
          </div>

          {/* Summary */}
          <div className="h-fit rounded-xl border border-white/10 bg-white/5 p-5">
            <h2 className="mb-4 text-lg font-semibold">Order Summary</h2>
            <div className="mb-4 space-y-2 text-sm">
              {cart.items.map((i) => (
                <div key={i.id} className="flex justify-between">
                  <span className="text-white/70">{i.productName} × {i.quantity}</span>
                  <span>${i.totalPrice.toFixed(2)}</span>
                </div>
              ))}
            </div>
            <dl className="space-y-2 text-sm">
              <div className="flex justify-between">
                <dt className="text-white/60">Subtotal</dt>
                <dd>${cart.subtotal.toFixed(2)}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-white/60">Tax (8%)</dt>
                <dd>${cart.taxTotal.toFixed(2)}</dd>
              </div>
              <div className="mt-3 flex justify-between border-t border-white/10 pt-3 text-base font-semibold">
                <dt>Total</dt>
                <dd>${cart.grandTotal.toFixed(2)}</dd>
              </div>
            </dl>
            {error && <div className="mt-4 rounded-lg bg-red-500/10 p-3 text-sm text-red-300">{error}</div>}
            <button
              type="submit"
              disabled={submitting}
              className="btn-primary mt-5 flex w-full items-center justify-center gap-2 px-6 py-3 disabled:opacity-60"
            >
              {submitting ? <Loader className="animate-spin" size={18} /> : null}
              {submitting ? 'Placing order...' : 'Place order'}
            </button>
          </div>
        </form>
      </div>

      <style>{`
        .cf-input {
          width: 100%;
          border-radius: 0.5rem;
          border: 1px solid rgba(255,255,255,0.1);
          background: rgba(255,255,255,0.05);
          padding: 0.5rem 0.75rem;
          font-size: 0.875rem;
          color: white;
          outline: none;
        }
        .cf-input:focus { border-color: rgba(96,165,250,0.5); }
      `}</style>
    </div>
  )
}

function Field({
  label,
  error,
  className = '',
  children,
}: {
  label: string
  error?: string
  className?: string
  children: React.ReactNode
}) {
  return (
    <label className={`block ${className}`}>
      <span className="mb-1 block text-xs text-white/60">{label}</span>
      {children}
      {error && <span className="mt-1 block text-xs text-red-400">{error}</span>}
    </label>
  )
}
