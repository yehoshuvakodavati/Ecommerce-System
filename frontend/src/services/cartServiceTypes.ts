// Backend AddToCartRequest shape (matches cart-service dto.AddToCartRequest)
export interface AddToCartRequest {
  productId: number
  variantId: number | null
  sku: string
  productName: string
  productImage: string | null
  quantity: number
  unitPrice: number
}
