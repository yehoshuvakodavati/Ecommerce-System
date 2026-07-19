export type ProductStatus = 'ACTIVE' | 'OUT_OF_STOCK' | 'DISCONTINUED'

export interface ProductSummary {
  id: number
  name: string
  slug: string
  sku: string
  price: number
  comparePrice: number | null
  primaryImageUrl: string | null
  status: ProductStatus
  discountPercentage: number
  stockQuantity: number
  avgRating: number | null
  reviewCount: number | null
  isFeatured: boolean | null
  inStock: boolean | null
  created_at: string
}

export interface ProductVariant {
  id: number
  sku: string
  name: string | null
  priceAdjustment: number | null
  weightAdjustment: number | null
  isActive: boolean
}

export interface ProductImage {
  id: number
  url: string
  altText: string | null
  sortOrder: number
  isPrimary: boolean
  variantId: number | null
}

export interface ProductAttribute {
  id: number
  name: string
  value: string
  displayOrder: number
}

export interface ProductCategory {
  id: number
  name: string
  slug: string | null
  isPrimary: boolean
}

export interface Product {
  id: number
  sellerId: number
  brandId: number | null
  brandName: string | null
  sku: string
  name: string
  slug: string
  description: string | null
  shortDescription: string | null
  price: number
  comparePrice: number | null
  costPrice: number | null
  weightKg: number | null
  status: ProductStatus
  discountPercentage: number
  stockQuantity: number
  inStock: boolean | null
  isActive: boolean
  isFeatured: boolean
  avgRating: number | null
  reviewCount: number | null
  seoTitle: string | null
  seoDescription: string | null
  metaKeywords: string | null
  created_at: string
  updated_at: string | null
  variants: ProductVariant[]
  images: ProductImage[]
  attributes: ProductAttribute[]
  categories: ProductCategory[]
  primaryCategoryId: number | null
}

export interface Category {
  id: number
  parentId: number | null
  name: string
  slug: string
  description: string | null
  imageUrl: string | null
  sortOrder: number
  isActive: boolean
  children: Category[]
}

export interface Brand {
  id: number
  name: string
  slug: string
  description: string | null
  logoUrl: string | null
  website: string | null
  isActive: boolean
}

export interface PageResponse<T> {
  content: T[]
  pageNumber: number
  pageSize: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
  hasNext: boolean
  hasPrevious: boolean
}

export interface ApiResponse<T> {
  success: boolean
  message: string | null
  data: T
  errors: string[] | null
  timestamp: string
  path: string | null
}
