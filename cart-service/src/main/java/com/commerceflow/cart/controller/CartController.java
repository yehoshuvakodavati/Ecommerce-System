package com.commerceflow.cart.controller;

import com.commerceflow.cart.dto.AddToCartRequest;
import com.commerceflow.cart.dto.CartResponse;
import com.commerceflow.cart.dto.CheckoutRequest;
import com.commerceflow.cart.dto.CheckoutResponse;
import com.commerceflow.cart.dto.UpdateCartItemRequest;
import com.commerceflow.cart.security.UserContextResolver;
import com.commerceflow.cart.service.CartService;
import com.commerceflow.cart.service.CheckoutService;
import com.commerceflow.common.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final CheckoutService checkoutService;
    private final UserContextResolver userContextResolver;

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart(
            @RequestParam(required = false) String sessionId,
            HttpServletRequest request) {
        Long userId = userContextResolver.getUserIdHeader(request) != null
                ? Long.valueOf(userContextResolver.getUserIdHeader(request)) : null;
        return ResponseEntity.ok(ApiResponse.success(cartService.getOrCreateCart(userId, sessionId)));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(
            @Valid @RequestBody AddToCartRequest body,
            @RequestParam(required = false) String sessionId,
            HttpServletRequest request) {
        Long userId = userContextResolver.getUserIdHeader(request) != null
                ? Long.valueOf(userContextResolver.getUserIdHeader(request)) : null;
        log.info("Add item to cart: productId={}, userId={}", body.getProductId(), userId);
        return ResponseEntity.ok(ApiResponse.success(
                cartService.addItem(userId, sessionId, body), "Item added to cart"));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<CartResponse>> updateItem(
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartItemRequest body,
            @RequestParam(required = false) String sessionId,
            HttpServletRequest request) {
        Long userId = userContextResolver.getUserIdHeader(request) != null
                ? Long.valueOf(userContextResolver.getUserIdHeader(request)) : null;
        return ResponseEntity.ok(ApiResponse.success(
                cartService.updateItem(userId, sessionId, itemId, body)));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(
            @PathVariable Long itemId,
            @RequestParam(required = false) String sessionId,
            HttpServletRequest request) {
        Long userId = userContextResolver.getUserIdHeader(request) != null
                ? Long.valueOf(userContextResolver.getUserIdHeader(request)) : null;
        return ResponseEntity.ok(ApiResponse.success(
                cartService.removeItem(userId, sessionId, itemId)));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> clearCart(
            @RequestParam(required = false) String sessionId,
            HttpServletRequest request) {
        Long userId = userContextResolver.getUserIdHeader(request) != null
                ? Long.valueOf(userContextResolver.getUserIdHeader(request)) : null;
        cartService.clearCart(userId, sessionId);
        return ResponseEntity.ok(ApiResponse.success(null, "Cart cleared"));
    }

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<CheckoutResponse>> checkout(
            @Valid @RequestBody CheckoutRequest body,
            HttpServletRequest request) {
        Long userId = userContextResolver.requireUserId(request);
        log.info("Checkout request for userId={}", userId);
        return ResponseEntity.ok(ApiResponse.success(checkoutService.checkout(userId, body)));
    }
}
