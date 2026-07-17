package com.commerceflow.cart.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Checkout request — converts the caller's active cart into an order.
 * The shipping address mirrors order-service's {@code CreateOrderRequest.AddressRequest}
 * so it can be forwarded verbatim.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutRequest {

    @Valid
    private AddressRequest shippingAddress;

    @Valid
    private AddressRequest billingAddress;

    private String currency = "USD";
    private String notes;
    private Long paymentMethodId;
    private String paymentProvider;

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
