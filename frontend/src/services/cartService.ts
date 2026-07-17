import axios, { AxiosError } from 'axios'
import type { ApiResponse } from '../types/product'
import type { AddToCartRequest as BackendAddToCart } from './cartServiceTypes'
import type { Cart, CheckoutRequest, CheckoutResponse } from '../types/cart'

const API_BASE_URL = import.meta.env.VITE_API_URL || '/api'

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export interface AddToCartRequest {
  productId: number
  variantId?: number | null
  sku: string
  productName: string
  productImage?: string | null
  quantity: number
  unitPrice: number
}

export const cartService = {
  async getCart(sessionId?: string): Promise<Cart> {
    const response = await api.get<ApiResponse<Cart>>('/cart', {
      params: sessionId ? { sessionId } : {},
    })
    return response.data.data
  },

  async addItem(item: AddToCartRequest, sessionId?: string): Promise<Cart> {
    const body: BackendAddToCart = {
      productId: item.productId,
      variantId: item.variantId ?? null,
      sku: item.sku,
      productName: item.productName,
      productImage: item.productImage ?? null,
      quantity: item.quantity,
      unitPrice: item.unitPrice,
    }
    const response = await api.post<ApiResponse<Cart>>('/cart/items', body, {
      params: sessionId ? { sessionId } : {},
    })
    return response.data.data
  },

  async updateItem(itemId: number, quantity: number, sessionId?: string): Promise<Cart> {
    const response = await api.put<ApiResponse<Cart>>(
      `/cart/items/${itemId}`,
      { quantity },
      { params: sessionId ? { sessionId } : {} }
    )
    return response.data.data
  },

  async removeItem(itemId: number, sessionId?: string): Promise<Cart> {
    const response = await api.delete<ApiResponse<Cart>>(`/cart/items/${itemId}`, {
      params: sessionId ? { sessionId } : {},
    })
    return response.data.data
  },

  async clearCart(sessionId?: string): Promise<void> {
    await api.delete('/cart', { params: sessionId ? { sessionId } : {} })
  },

  async checkout(request: CheckoutRequest): Promise<CheckoutResponse> {
    try {
      const response = await api.post<ApiResponse<CheckoutResponse>>('/cart/checkout', request)
      return response.data.data
    } catch (e) {
      const err = e as AxiosError<ApiResponse<unknown>>
      throw new Error(err.response?.data?.message || 'Checkout failed')
    }
  },
}
