package com.commerceflow.cart.service;

import com.commerceflow.cart.dto.CheckoutRequest;
import com.commerceflow.cart.dto.CheckoutResponse;
import com.commerceflow.cart.entity.Cart;
import com.commerceflow.cart.entity.CartItem;
import com.commerceflow.cart.repository.CartRepository;
import com.commerceflow.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Converts an active cart into an order by calling order-service, then marks
 * the cart {@code CONVERTED}. The order saga runs asynchronously via Kafka
 * (inventory reservation → payment); this method returns the orderNumber so
 * the client can poll {@code GET /orders/number/{orderNumber}} for status.
 *
 * <p>The {@code CreateOrderRequest} payload is built as a {@code Map} to avoid
 * a compile dependency on order-service's DTO. The field names mirror
 * {@code com.ecommerce.order_service.dto.CreateOrderRequest} exactly.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final CartRepository cartRepository;
    private final CartService cartService;
    private final RestTemplate loadBalancedRestTemplate;

    @Value("${app.order-service.name:order-service}")
    private String orderServiceName;

    @Value("${app.order-service.create-order-path:/orders}")
    private String createOrderPath;

    @Transactional
    public CheckoutResponse checkout(Long userId, CheckoutRequest request) {
        if (userId == null) {
            throw BusinessException.unauthorized("Checkout requires an authenticated user");
        }
        Cart cart = cartService.requireActiveCart(userId, null);
        if (cart.getItems().isEmpty()) {
            throw BusinessException.badRequest("Cannot checkout an empty cart");
        }
        if (request.getShippingAddress() == null) {
            throw BusinessException.badRequest("Shipping address is required");
        }

        Map<String, Object> orderPayload = buildCreateOrderPayload(cart, request);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(orderPayload, headers);

        String url = "http://" + orderServiceName + createOrderPath;
        Map<String, Object> apiResponse;
        try {
            // OrderController returns ApiResponse<OrderResponse>; we only need the nested data.
            apiResponse = loadBalancedRestTemplate.postForObject(url, entity, Map.class);
        } catch (RestClientException e) {
            log.error("Order-service call failed for cart {}: {}", cart.getId(), e.getMessage());
            throw BusinessException.conflict("Failed to create order: " + e.getMessage());
        }

        if (apiResponse == null || !Boolean.TRUE.equals(apiResponse.get("success"))) {
            String message = apiResponse != null ? String.valueOf(apiResponse.get("message")) : "Unknown error";
            throw BusinessException.conflict("Order creation failed: " + message);
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> orderData = (Map<String, Object>) apiResponse.get("data");
        Long orderId = orderData.get("id") != null ? ((Number) orderData.get("id")).longValue() : null;
        String orderNumber = (String) orderData.get("orderNumber");
        String status = (String) orderData.get("status");
        BigDecimal grandTotal = orderData.get("grandTotal") != null
                ? new BigDecimal(String.valueOf(orderData.get("grandTotal")))
                : cart.getGrandTotal();

        // Mark cart as converted
        cart.setStatus(Cart.CartStatus.CONVERTED);
        cart.setConvertedAt(LocalDateTime.now());
        cartRepository.save(cart);
        log.info("Cart {} converted to order {}", cart.getId(), orderNumber);

        return CheckoutResponse.builder()
                .orderId(orderId)
                .orderNumber(orderNumber)
                .status(status)
                .grandTotal(grandTotal)
                .message("Order placed successfully. Payment is being processed.")
                .build();
    }

    private Map<String, Object> buildCreateOrderPayload(Cart cart, CheckoutRequest request) {
        List<Map<String, Object>> items = cart.getItems().stream()
                .map(this::mapItem)
                .collect(Collectors.toList());

        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", cart.getUserId());
        payload.put("items", items);
        payload.put("shippingAddress", mapAddress(request.getShippingAddress()));
        if (request.getBillingAddress() != null) {
            payload.put("billingAddress", mapAddress(request.getBillingAddress()));
        }
        payload.put("currency", request.getCurrency() != null ? request.getCurrency() : cart.getCurrency());
        if (request.getNotes() != null) {
            payload.put("notes", request.getNotes());
        }
        if (request.getPaymentMethodId() != null) {
            payload.put("paymentMethodId", request.getPaymentMethodId());
        }
        return payload;
    }

    private Map<String, Object> mapItem(CartItem item) {
        Map<String, Object> m = new HashMap<>();
        m.put("productId", item.getProductId());
        m.put("variantId", item.getVariantId());
        m.put("sku", item.getSku());
        m.put("productName", item.getProductName());
        m.put("productImage", item.getProductImage());
        m.put("quantity", item.getQuantity());
        m.put("unitPrice", item.getUnitPrice());
        return m;
    }

    private Map<String, Object> mapAddress(CheckoutRequest.AddressRequest addr) {
        Map<String, Object> m = new HashMap<>();
        m.put("recipientName", addr.getRecipientName());
        m.put("streetAddress", addr.getStreetAddress());
        m.put("apartmentSuite", addr.getApartmentSuite());
        m.put("city", addr.getCity());
        m.put("stateProvince", addr.getStateProvince());
        m.put("postalCode", addr.getPostalCode());
        m.put("country", addr.getCountry() != null ? addr.getCountry() : "US");
        m.put("phone", addr.getPhone());
        return m;
    }
}
