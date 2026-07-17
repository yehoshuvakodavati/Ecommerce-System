package com.ecommerce.order_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotEmpty(message = "Order must contain at least one item")
    @Valid
    private List<OrderItemRequest> items;

    @NotNull(message = "Shipping address is required")
    @Valid
    private AddressRequest shippingAddress;

    private AddressRequest billingAddress;

    @NotBlank(message = "Currency is required")
    private String currency = "USD";

    private String notes;
    private Long paymentMethodId;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;
        private Long variantId;
        @NotBlank(message = "SKU is required")
        private String sku;
        @NotBlank(message = "Product name is required")
        private String productName;
        private String productImage;
        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
        @NotNull(message = "Unit price is required")
        private BigDecimal unitPrice;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AddressRequest {
        @NotBlank(message = "Recipient name is required")
        private String recipientName;
        @NotBlank(message = "Street address is required")
        private String streetAddress;
        private String apartmentSuite;
        @NotBlank(message = "City is required")
        private String city;
        @NotBlank(message = "State/Province is required")
        private String stateProvince;
        @NotBlank(message = "Postal code is required")
        private String postalCode;
        private String country = "US";
        private String phone;
    }
}
