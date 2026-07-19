import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { motion } from 'framer-motion'
import { ArrowLeft, Save, Upload, Loader2, X, Star, Image as ImageIcon } from 'lucide-react'
import { productService } from '../../services/productService'
import { useAuth } from '../../hooks/useAuth'
import type { Brand, Category, Product, ProductStatus } from '../../types/product'

const STATUSES: ProductStatus[] = ['ACTIVE', 'OUT_OF_STOCK', 'DISCONTINUED']

interface ImageRow { url: string; altText: string; isPrimary: boolean; sortOrder: number }

export default function AdminProductFormPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const isEdit = !!id

  const [categories, setCategories] = useState<Category[]>([])
  const [brands, setBrands] = useState<Brand[]>([])
  const [loading, setLoading] = useState(isEdit)
  const [saving, setSaving] = useState(false)
  const [uploading, setUploading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const [form, setForm] = useState({
    sku: '', name: '', slug: '', description: '', shortDescription: '',
    price: '', comparePrice: '', costPrice: '', weightKg: '',
    status: 'ACTIVE' as ProductStatus, discountPercentage: '', stockQuantity: '',
    isActive: true, isFeatured: false,
    brandId: '' as number | '', categoryIds: [] as number[], primaryCategoryId: '' as number | '',
    seoTitle: '', seoDescription: '', metaKeywords: '',
  })
  const [images, setImages] = useState<ImageRow[]>([])

  useEffect(() => {
    productService.getCategories().then(setCategories).catch(() => {})
    productService.getBrands().then(setBrands).catch(() => {})
  }, [])

  useEffect(() => {
    if (!isEdit) return
    ;(async () => {
      try {
        const p: Product = await productService.getProduct(Number(id))
        setForm({
          sku: p.sku, name: p.name, slug: p.slug, description: p.description ?? '',
          shortDescription: p.shortDescription ?? '',
          price: String(p.price ?? ''), comparePrice: p.comparePrice ? String(p.comparePrice) : '',
          costPrice: p.costPrice ? String(p.costPrice) : '', weightKg: p.weightKg ? String(p.weightKg) : '',
          status: p.status, discountPercentage: p.discountPercentage ? String(p.discountPercentage) : '',
          stockQuantity: p.stockQuantity != null ? String(p.stockQuantity) : '',
          isActive: p.isActive, isFeatured: p.isFeatured,
          brandId: p.brandId ?? '',
          categoryIds: p.categories.map((c) => c.id),
          primaryCategoryId: p.primaryCategoryId ?? (p.categories.find((c) => c.isPrimary)?.id ?? ''),
          seoTitle: p.seoTitle ?? '', seoDescription: p.seoDescription ?? '', metaKeywords: p.metaKeywords ?? '',
        })
        setImages(p.images
          .sort((a, b) => a.sortOrder - b.sortOrder)
          .map((img) => ({ url: img.url, altText: img.altText ?? '', isPrimary: img.isPrimary, sortOrder: img.sortOrder })))
      } catch {
        setError('Failed to load product for editing.')
      } finally {
        setLoading(false)
      }
    })()
  }, [id, isEdit])

  const set = <K extends keyof typeof form>(key: K, value: (typeof form)[K]) =>
    setForm((f) => ({ ...f, [key]: value }))

  const slugify = (s: string) => s.toLowerCase().trim().replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '')

  const handleUpload = async (files: FileList | null) => {
    if (!files || files.length === 0) return
    setUploading(true)
    try {
      for (const file of Array.from(files)) {
        const url = await productService.uploadImage(file)
        setImages((prev) => [...prev, {
          url, altText: '', isPrimary: prev.length === 0,
          sortOrder: prev.length,
        }])
      }
    } catch {
      setError('Image upload failed. Is MinIO running?')
    } finally {
      setUploading(false)
    }
  }

  const removeImage = (idx: number) => {
    setImages((prev) => {
      const next = prev.filter((_, i) => i !== idx)
      // Reassign primary if we removed the primary
      if (!next.some((img) => img.isPrimary) && next.length > 0) next[0].isPrimary = true
      return next.map((img, i) => ({ ...img, sortOrder: i }))
    })
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setSaving(true); setError(null)
    try {
      const price = parseFloat(form.price)
      if (isNaN(price) || price < 0) throw new Error('Price must be a non-negative number.')

      // Shared, role-agnostic fields. sellerId is required only on create.
      const base = {
        brandId: form.brandId || null,
        sku: form.sku, name: form.name,
        slug: form.slug || slugify(form.name),
        description: form.description || undefined,
        shortDescription: form.shortDescription || undefined,
        price,
        comparePrice: form.comparePrice ? parseFloat(form.comparePrice) : undefined,
        costPrice: form.costPrice ? parseFloat(form.costPrice) : undefined,
        weightKg: form.weightKg ? parseFloat(form.weightKg) : undefined,
        status: form.status,
        discountPercentage: form.discountPercentage ? parseFloat(form.discountPercentage) : 0,
        stockQuantity: form.stockQuantity !== '' ? parseInt(form.stockQuantity, 10) : 0,
        isActive: form.isActive, isFeatured: form.isFeatured,
        categoryIds: form.categoryIds,
        primaryCategoryId: form.primaryCategoryId || (form.categoryIds[0] ?? undefined),
        images: images.map((img) => ({
          url: img.url, altText: img.altText || undefined, isPrimary: img.isPrimary, sortOrder: img.sortOrder,
        })),
        seoTitle: form.seoTitle || undefined,
        seoDescription: form.seoDescription || undefined,
        metaKeywords: form.metaKeywords || undefined,
      }

      if (isEdit) {
        await productService.updateProduct(Number(id), base)
      } else {
        // sellerId is required on create; use the authenticated admin/seller id.
        await productService.createProduct({ ...base, sellerId: Number(user?.id ?? 1) })
      }
      navigate('/admin/products')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save product.')
    } finally {
      setSaving(false)
    }
  }

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-dark-900">
        <Loader2 className="h-8 w-8 animate-spin text-brand-500" />
      </div>
    )
  }

  const inputCls = 'w-full rounded-xl border border-white/10 bg-white/5 px-4 py-2.5 text-sm text-white placeholder:text-white/40 focus:border-brand-400/50 focus:outline-none input-glow'
  const labelCls = 'mb-1.5 block text-xs font-medium uppercase tracking-wide text-white/50'

  return (
    <div className="min-h-screen bg-dark-900 text-white">
      <div className="mx-auto max-w-4xl px-4 py-8">
        <button onClick={() => navigate('/admin/products')}
          className="mb-6 flex items-center gap-2 text-sm text-white/50 transition hover:text-white">
          <ArrowLeft size={16} /> Back to products
        </button>

        <h1 className="mb-8 text-3xl font-bold gradient-text">
          {isEdit ? 'Edit Product' : 'Add New Product'}
        </h1>

        {error && (
          <div className="mb-6 flex items-center gap-2 rounded-xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-400">
            <X size={16} /> {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-6">
          {/* Basics */}
          <div className="glass-card space-y-4 p-6">
            <h2 className="text-lg font-semibold text-white">Basic information</h2>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="sm:col-span-2">
                <label className={labelCls}>Name *</label>
                <input className={inputCls} value={form.name} required
                  onChange={(e) => set('name', e.target.value)} placeholder="Pro Laptop 15" />
              </div>
              <div>
                <label className={labelCls}>SKU *</label>
                <input className={inputCls} value={form.sku} required disabled={isEdit}
                  onChange={(e) => set('sku', e.target.value)} placeholder="LAPTOP-001" />
                {isEdit && <p className="mt-1 text-xs text-white/30">SKU is immutable after creation.</p>}
              </div>
              <div>
                <label className={labelCls}>Slug</label>
                <input className={inputCls} value={form.slug}
                  onChange={(e) => set('slug', e.target.value)} placeholder="auto-generated from name" />
              </div>
              <div className="sm:col-span-2">
                <label className={labelCls}>Short description</label>
                <input className={inputCls} value={form.shortDescription}
                  onChange={(e) => set('shortDescription', e.target.value)} placeholder="One-line summary for cards" />
              </div>
              <div className="sm:col-span-2">
                <label className={labelCls}>Description</label>
                <textarea rows={4} className={inputCls} value={form.description}
                  onChange={(e) => set('description', e.target.value)} placeholder="Full product description" />
              </div>
            </div>
          </div>

          {/* Pricing & inventory */}
          <div className="glass-card space-y-4 p-6">
            <h2 className="text-lg font-semibold text-white">Pricing & inventory</h2>
            <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
              <div>
                <label className={labelCls}>Price *</label>
                <input type="number" step="0.01" min="0" className={inputCls} value={form.price} required
                  onChange={(e) => set('price', e.target.value)} placeholder="1299.99" />
              </div>
              <div>
                <label className={labelCls}>Compare price</label>
                <input type="number" step="0.01" min="0" className={inputCls} value={form.comparePrice}
                  onChange={(e) => set('comparePrice', e.target.value)} placeholder="1499.99" />
              </div>
              <div>
                <label className={labelCls}>Discount %</label>
                <input type="number" step="0.01" min="0" max="100" className={inputCls} value={form.discountPercentage}
                  onChange={(e) => set('discountPercentage', e.target.value)} placeholder="0" />
              </div>
              <div>
                <label className={labelCls}>Stock qty</label>
                <input type="number" min="0" className={inputCls} value={form.stockQuantity}
                  onChange={(e) => set('stockQuantity', e.target.value)} placeholder="0" />
              </div>
              <div>
                <label className={labelCls}>Cost price</label>
                <input type="number" step="0.01" min="0" className={inputCls} value={form.costPrice}
                  onChange={(e) => set('costPrice', e.target.value)} placeholder="0" />
              </div>
              <div>
                <label className={labelCls}>Weight (kg)</label>
                <input type="number" step="0.001" min="0" className={inputCls} value={form.weightKg}
                  onChange={(e) => set('weightKg', e.target.value)} placeholder="0" />
              </div>
              <div>
                <label className={labelCls}>Status</label>
                <select className={inputCls} value={form.status}
                  onChange={(e) => set('status', e.target.value as ProductStatus)}>
                  {STATUSES.map((s) => <option key={s} value={s}>{s.replace('_', ' ')}</option>)}
                </select>
              </div>
              <div className="flex items-end gap-4 pb-1">
                <label className="flex items-center gap-2 text-sm text-white/80">
                  <input type="checkbox" checked={form.isActive}
                    onChange={(e) => set('isActive', e.target.checked)}
                    className="h-4 w-4 rounded border-white/20 bg-white/5 accent-brand-500" /> Active
                </label>
                <label className="flex items-center gap-2 text-sm text-white/80">
                  <input type="checkbox" checked={form.isFeatured}
                    onChange={(e) => set('isFeatured', e.target.checked)}
                    className="h-4 w-4 rounded border-white/20 bg-white/5 accent-brand-500" /> Featured
                </label>
              </div>
            </div>
          </div>

          {/* Organization */}
          <div className="glass-card space-y-4 p-6">
            <h2 className="text-lg font-semibold text-white">Organization</h2>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className={labelCls}>Brand</label>
                <select className={inputCls} value={form.brandId}
                  onChange={(e) => set('brandId', e.target.value ? Number(e.target.value) : '')}>
                  <option value="">No brand</option>
                  {brands.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
                </select>
              </div>
              <div>
                <label className={labelCls}>Primary category</label>
                <select className={inputCls} value={form.primaryCategoryId}
                  onChange={(e) => set('primaryCategoryId', e.target.value ? Number(e.target.value) : '')}>
                  <option value="">— Select —</option>
                  {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              </div>
              <div className="sm:col-span-2">
                <label className={labelCls}>Categories</label>
                <div className="flex flex-wrap gap-2 rounded-xl border border-white/10 bg-white/5 p-3">
                  {categories.map((c) => {
                    const checked = form.categoryIds.includes(c.id)
                    return (
                      <button type="button" key={c.id}
                        onClick={() => set('categoryIds', checked
                          ? form.categoryIds.filter((x) => x !== c.id)
                          : [...form.categoryIds, c.id])}
                        className={`rounded-lg border px-3 py-1.5 text-xs transition ${
                          checked
                            ? 'border-brand-400/50 bg-brand-500/20 text-brand-300'
                            : 'border-white/10 bg-white/5 text-white/60 hover:bg-white/10'
                        }`}>
                        {c.name}
                      </button>
                    )
                  })}
                </div>
              </div>
            </div>
          </div>

          {/* Images */}
          <div className="glass-card space-y-4 p-6">
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-semibold text-white">Images</h2>
              <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-white transition hover:bg-white/10">
                {uploading ? <Loader2 size={16} className="animate-spin" /> : <Upload size={16} />}
                {uploading ? 'Uploading...' : 'Upload'}
                <input type="file" accept="image/*" multiple className="hidden"
                  onChange={(e) => handleUpload(e.target.files)} disabled={uploading} />
              </label>
            </div>
            {images.length === 0 ? (
              <div className="flex flex-col items-center gap-2 py-8 text-white/40">
                <ImageIcon size={32} /> <span className="text-sm">No images yet. Upload product photos.</span>
              </div>
            ) : (
              <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
                {images.map((img, idx) => (
                  <motion.div key={idx} initial={{ opacity: 0, scale: 0.9 }} animate={{ opacity: 1, scale: 1 }}
                    className="group relative overflow-hidden rounded-xl border border-white/10">
                    <img src={img.url} alt={img.altText} className="aspect-square w-full object-cover" />
                    {img.isPrimary && (
                      <span className="absolute left-1.5 top-1.5 flex items-center gap-1 rounded-full bg-amber-500/90 px-2 py-0.5 text-xs font-medium text-black">
                        <Star size={10} className="fill-black" /> Primary
                      </span>
                    )}
                    <div className="absolute inset-0 flex items-center justify-center gap-2 bg-black/60 opacity-0 transition group-hover:opacity-100">
                      {!img.isPrimary && (
                        <button type="button" onClick={() => setImages((prev) => prev.map((im, i) => ({ ...im, isPrimary: i === idx })))}
                          className="rounded-lg bg-amber-500/80 p-2 text-black hover:bg-amber-400" title="Set primary">
                          <Star size={14} />
                        </button>
                      )}
                      <button type="button" onClick={() => removeImage(idx)}
                        className="rounded-lg bg-red-500/80 p-2 text-white hover:bg-red-400" title="Remove">
                        <X size={14} />
                      </button>
                    </div>
                  </motion.div>
                ))}
              </div>
            )}
            <p className="text-xs text-white/30">
              Upload stores images in MinIO (S3-compatible). The first image is primary by default.
            </p>
          </div>

          {/* SEO */}
          <div className="glass-card space-y-4 p-6">
            <h2 className="text-lg font-semibold text-white">SEO (optional)</h2>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div><label className={labelCls}>SEO title</label><input className={inputCls} value={form.seoTitle} onChange={(e) => set('seoTitle', e.target.value)} /></div>
              <div><label className={labelCls}>Meta keywords</label><input className={inputCls} value={form.metaKeywords} onChange={(e) => set('metaKeywords', e.target.value)} /></div>
              <div className="sm:col-span-2"><label className={labelCls}>SEO description</label><input className={inputCls} value={form.seoDescription} onChange={(e) => set('seoDescription', e.target.value)} /></div>
            </div>
          </div>

          {/* Actions */}
          <div className="flex items-center justify-end gap-3">
            <button type="button" onClick={() => navigate('/admin/products')}
              className="rounded-xl border border-white/10 bg-white/5 px-6 py-3 text-sm text-white/70 transition hover:bg-white/10">
              Cancel
            </button>
            <button type="submit" disabled={saving}
              className="btn-primary flex items-center gap-2 px-6 py-3 disabled:opacity-50">
              {saving ? <Loader2 size={18} className="animate-spin" /> : <Save size={18} />}
              {isEdit ? 'Save changes' : 'Create product'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
