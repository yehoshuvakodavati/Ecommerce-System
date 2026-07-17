import axios from 'axios'
import type {
  ApiResponse,
  Brand,
  Category,
  PageResponse,
  Product,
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
  sort?: string
  page?: number
  size?: number
}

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
}
