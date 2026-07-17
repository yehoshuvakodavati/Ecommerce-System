package com.ecommerce.order_service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {

    private Long id;
    private String orderNumber;
    private Long userId;
    private String status;
    private String currency;
    private BigDecimal subtotal;
    private BigDecimal shippingCost;
    private BigDecimal taxAmount;
    private BigDecimal discountAmount;
    private BigDecimal grandTotal;
    private Integer itemsCount;
    private String notes;

    @JsonProperty("placed_at")
    private LocalDateTime placedAt;

    @JsonProperty("paid_at")
    private LocalDateTime paidAt;

    @JsonProperty("shipped_at")
    private LocalDateTime shippedAt;

    @JsonProperty("delivered_at")
    private LocalDateTime deliveredAt;

    private List<OrderItemResponse> items;
    private ShippingDetailsResponse shippingDetails;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemResponse {
        private Long id;
        private Long productId;
        private Long variantId;
        private String sku;
        private String productName;
        private String productImage;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal totalPrice;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShippingDetailsResponse {
        private Long id;
        private String recipientName;
        private String streetAddress;
        private String apartmentSuite;
        private String city;
        private String stateProvince;
        private String postalCode;
        private String country;
        private String phone;
        private String carrier;
        private String trackingNumber;

        @JsonProperty("estimated_delivery")
        private LocalDateTime estimatedDelivery;
    }
}
