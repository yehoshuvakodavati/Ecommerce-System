import { create } from 'zustand'
import { cartService } from '../services/cartService'
import type { Cart } from '../types/cart'

interface CartState {
  cart: Cart | null
  loading: boolean
  error: string | null
  fetchCart: () => Promise<void>
  setCart: (cart: Cart) => void
  clear: () => void
}

export const useCartStore = create<CartState>((set) => ({
  cart: null,
  loading: false,
  error: null,
  fetchCart: async () => {
    if (!localStorage.getItem('accessToken')) return
    set({ loading: true, error: null })
    try {
      const cart = await cartService.getCart()
      set({ cart, loading: false })
    } catch (e) {
      set({ loading: false, error: (e as Error).message })
    }
  },
  setCart: (cart) => set({ cart }),
  clear: () => set({ cart: null }),
}))

export const cartItemCount = (cart: Cart | null): number =>
  cart?.items.reduce((sum, i) => sum + i.quantity, 0) ?? 0
