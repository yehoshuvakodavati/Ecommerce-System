export interface CartItem {
  id: number
  productId: number
  variantId: number | null
  sku: string
  productName: string
  productImage: string | null
  quantity: number
  unitPrice: number
  totalPrice: number
}

export interface Cart {
  id: number
  userId: number | null
  sessionId: string | null
  status: string
  currency: string
  subtotal: number
  discountTotal: number
  taxTotal: number
  grandTotal: number
  itemCount: number
  created_at: string
  updated_at: string
  items: CartItem[]
}

export interface AddressRequest {
  recipientName: string
  streetAddress: string
  apartmentSuite?: string
  city: string
  stateProvince: string
  postalCode: string
  country?: string
  phone?: string
}

export interface CheckoutRequest {
  shippingAddress: AddressRequest
  billingAddress?: AddressRequest
  currency?: string
  notes?: string
  paymentMethodId?: number
  paymentProvider?: string
}

export interface CheckoutResponse {
  orderId: number
  orderNumber: string
  status: string
  grandTotal: number
  message: string
}
