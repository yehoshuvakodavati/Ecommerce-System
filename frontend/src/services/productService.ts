import axios from 'axios'
import type {
  ApiResponse,
  Brand,
  Category,
  PageResponse,
  Product,
  ProductStatus,
  ProductSummary,
} from '../types/product'

const API_BASE_URL = import.meta.env.VITE_API_URL || '/api'

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
})

// Attach access token to every request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export interface ProductSearchParams {
  q?: string
  categoryId?: number
  brandId?: number
  minPrice?: number
  maxPrice?: number
  inStockOnly?: boolean
  sort?: string
  page?: number
  size?: number
}

export interface CreateProductPayload {
  sellerId: number
  brandId?: number | null
  sku: string
  name: string
  slug: string
  description?: string
  shortDescription?: string
  price: number
  comparePrice?: number
  costPrice?: number
  weightKg?: number
  status?: ProductStatus
  discountPercentage?: number
  stockQuantity?: number
  isActive?: boolean
  isFeatured?: boolean
  categoryIds?: number[]
  primaryCategoryId?: number
  images?: { url: string; altText?: string; isPrimary?: boolean; sortOrder?: number }[]
  variants?: { sku: string; name?: string; priceAdjustment?: number; isActive?: boolean }[]
  attributes?: { name: string; value: string; displayOrder?: number }[]
}

export type UpdateProductPayload = Partial<CreateProductPayload>

export const productService = {
  async listProducts(params: ProductSearchParams = {}): Promise<PageResponse<ProductSummary>> {
    const response = await api.get<ApiResponse<PageResponse<ProductSummary>>>('/products', {
      params: { page: 0, size: 20, ...params },
    })
    return response.data.data
  },

  async getProduct(id: number): Promise<Product> {
    const response = await api.get<ApiResponse<Product>>(`/products/${id}`)
    return response.data.data
  },

  async getBySlug(slug: string): Promise<Product> {
    const response = await api.get<ApiResponse<Product>>(`/products/slug/${slug}`)
    return response.data.data
  },

  async getFeatured(): Promise<ProductSummary[]> {
    const response = await api.get<ApiResponse<ProductSummary[]>>('/products/featured')
    return response.data.data
  },

  async getLatest(): Promise<ProductSummary[]> {
    const response = await api.get<ApiResponse<ProductSummary[]>>('/products/latest')
    return response.data.data
  },

  async getByCategory(categoryId: number, page = 0, size = 20): Promise<PageResponse<ProductSummary>> {
    const response = await api.get<ApiResponse<PageResponse<ProductSummary>>>(
      `/products/category/${categoryId}`,
      { params: { page, size } }
    )
    return response.data.data
  },

  async getRelated(id: number): Promise<PageResponse<ProductSummary>> {
    const response = await api.get<ApiResponse<PageResponse<ProductSummary>>>(`/products/${id}/related`)
    return response.data.data
  },

  async getCategories(): Promise<Category[]> {
    const response = await api.get<ApiResponse<Category[]>>('/categories')
    return response.data.data
  },

  async getBrands(): Promise<Brand[]> {
    const response = await api.get<ApiResponse<Brand[]>>('/brands')
    return response.data.data
  },

  // ============ Admin / Seller write operations ============

  async createProduct(payload: CreateProductPayload): Promise<Product> {
    const response = await api.post<ApiResponse<Product>>('/products', payload)
    return response.data.data
  },

  async updateProduct(id: number, payload: UpdateProductPayload): Promise<Product> {
    const response = await api.put<ApiResponse<Product>>(`/products/${id}`, payload)
    return response.data.data
  },

  async deleteProduct(id: number): Promise<void> {
    await api.delete<ApiResponse<void>>(`/products/${id}`)
  },

  async uploadImage(file: File): Promise<string> {
    const form = new FormData()
    form.append('file', file)
    const response = await api.post<ApiResponse<{ url: string }>>('/products/images', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    return response.data.data.url
  },
}
