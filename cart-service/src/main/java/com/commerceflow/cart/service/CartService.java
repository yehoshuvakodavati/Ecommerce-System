package com.commerceflow.cart.service;

import com.commerceflow.cart.dto.AddToCartRequest;
import com.commerceflow.cart.dto.CartResponse;
import com.commerceflow.cart.dto.UpdateCartItemRequest;
import com.commerceflow.cart.entity.Cart;
import com.commerceflow.cart.entity.CartItem;
import com.commerceflow.cart.kafka.CartEventProducer;
import com.commerceflow.cart.repository.CartItemRepository;
import com.commerceflow.cart.repository.CartRepository;
import com.commerceflow.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository itemRepository;
    private final CartEventProducer eventProducer;

    // ===================== Cart retrieval / creation =====================

    @Transactional
    public CartResponse getOrCreateCart(Long userId, String sessionId) {
        Cart cart = findOrCreateCart(userId, sessionId);
        return mapToResponse(cart);
    }

    private Cart findOrCreateCart(Long userId, String sessionId) {
        if (userId != null) {
            Optional<Cart> existing = cartRepository.findByUserIdAndStatus(userId, Cart.CartStatus.ACTIVE);
            if (existing.isPresent()) return existing.get();
        } else if (sessionId != null && !sessionId.isBlank()) {
            Optional<Cart> existing = cartRepository.findBySessionIdAndStatus(sessionId, Cart.CartStatus.ACTIVE);
            if (existing.isPresent()) return existing.get();
        }
        Cart cart = Cart.builder()
                .userId(userId)
                .sessionId(userId == null ? (sessionId != null ? sessionId : UUID.randomUUID().toString()) : null)
                .status(Cart.CartStatus.ACTIVE)
                .currency("USD")
                .build();
        Cart saved = cartRepository.save(cart);
        eventProducer.publishCartCreated(saved);
        log.info("Created cart: id={}, userId={}, sessionId={}", saved.getId(), userId, saved.getSessionId());
        return saved;
    }

    // ===================== Items =====================

    @Transactional
    public CartResponse addItem(Long userId, String sessionId, AddToCartRequest request) {
        Cart cart = findOrCreateCart(userId, sessionId);
        Optional<CartItem> existing = itemRepository
                .findByCartIdAndProductIdAndVariantId(cart.getId(), request.getProductId(), request.getVariantId());

        boolean isNew = existing.isEmpty();
        CartItem item = existing.orElseGet(() -> CartItem.builder()
                .cartId(cart.getId())
                .cart(cart)
                .productId(request.getProductId())
                .variantId(request.getVariantId())
                .sku(request.getSku())
                .productName(request.getProductName())
                .productImage(request.getProductImage())
                .quantity(0)
                .unitPrice(request.getUnitPrice())
                .build());

        item.setQuantity(item.getQuantity() + request.getQuantity());
        item.setTotalPrice(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        itemRepository.save(item);

        // Keep the in-memory cart collection in sync so mapToResponse sees the new item.
        if (isNew && !cart.getItems().contains(item)) {
            cart.getItems().add(item);
        }

        recalculateTotals(cart);
        cartRepository.save(cart);

        if (isNew) {
            eventProducer.publishCartItemAdded(cart, item);
        }
        log.info("Added item to cart {}: productId={}, qty={}", cart.getId(), request.getProductId(), item.getQuantity());
        return mapToResponse(cart);
    }

    @Transactional
    public CartResponse updateItem(Long userId, String sessionId, Long itemId, UpdateCartItemRequest request) {
        Cart cart = requireActiveCart(userId, sessionId);
        CartItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> BusinessException.notFound("CartItem", itemId));
        if (!item.getCartId().equals(cart.getId())) {
            throw BusinessException.forbidden("Item does not belong to your cart");
        }
        if (request.getQuantity() <= 0) {
            itemRepository.delete(item);
            cart.getItems().removeIf(i -> i.getId().equals(itemId));
            log.info("Removed cart item {}", itemId);
        } else {
            item.setQuantity(request.getQuantity());
            item.setTotalPrice(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            itemRepository.save(item);
            log.info("Updated cart item {}: qty={}", itemId, request.getQuantity());
        }
        recalculateTotals(cart);
        cartRepository.save(cart);
        return mapToResponse(cart);
    }

    @Transactional
    public CartResponse removeItem(Long userId, String sessionId, Long itemId) {
        Cart cart = requireActiveCart(userId, sessionId);
        CartItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> BusinessException.notFound("CartItem", itemId));
        if (!item.getCartId().equals(cart.getId())) {
            throw BusinessException.forbidden("Item does not belong to your cart");
        }
        itemRepository.delete(item);
        cart.getItems().removeIf(i -> i.getId().equals(itemId));
        recalculateTotals(cart);
        cartRepository.save(cart);
        log.info("Removed cart item {}", itemId);
        return mapToResponse(cart);
    }

    @Transactional
    public void clearCart(Long userId, String sessionId) {
        Cart cart = requireActiveCart(userId, sessionId);
        itemRepository.deleteAll(itemRepository.findByCartIdOrderByCreatedAtAsc(cart.getId()));
        cart.getItems().clear();
        cart.setSubtotal(BigDecimal.ZERO);
        cart.setTaxTotal(BigDecimal.ZERO);
        cart.setGrandTotal(BigDecimal.ZERO);
        cartRepository.save(cart);
        log.info("Cleared cart {}", cart.getId());
    }

    // ===================== Helpers =====================

    public Cart requireActiveCart(Long userId, String sessionId) {
        if (userId != null) {
            return cartRepository.findByUserIdAndStatus(userId, Cart.CartStatus.ACTIVE)
                    .orElseThrow(() -> BusinessException.notFound("Cart", "userId=" + userId));
        }
        if (sessionId != null) {
            return cartRepository.findBySessionIdAndStatus(sessionId, Cart.CartStatus.ACTIVE)
                    .orElseThrow(() -> BusinessException.notFound("Cart", "sessionId=" + sessionId));
        }
        throw BusinessException.badRequest("Either userId or sessionId is required");
    }

    /**
     * Recompute subtotal/tax/grandTotal from the current items. Tax is 8% to
     * match order-service's saga computation so the cart total equals the
     * eventual order total.
     */
    public void recalculateTotals(Cart cart) {
        BigDecimal subtotal = cart.getItems().stream()
                .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tax = subtotal.multiply(new BigDecimal("0.08"));
        cart.setSubtotal(subtotal);
        cart.setTaxTotal(tax);
        cart.setGrandTotal(subtotal.add(tax).subtract(cart.getDiscountTotal()));
    }

    private CartResponse mapToResponse(Cart cart) {
        return CartResponse.builder()
                .id(cart.getId())
                .userId(cart.getUserId())
                .sessionId(cart.getSessionId())
                .status(cart.getStatus().name())
                .currency(cart.getCurrency())
                .subtotal(cart.getSubtotal())
                .discountTotal(cart.getDiscountTotal())
                .taxTotal(cart.getTaxTotal())
                .grandTotal(cart.getGrandTotal())
                .itemCount(cart.getItems().size())
                .createdAt(cart.getCreatedAt())
                .updatedAt(cart.getUpdatedAt())
                .items(cart.getItems().stream()
                        .map(i -> CartResponse.CartItemResponse.builder()
                                .id(i.getId())
                                .productId(i.getProductId())
                                .variantId(i.getVariantId())
                                .sku(i.getSku())
                                .productName(i.getProductName())
                                .productImage(i.getProductImage())
                                .quantity(i.getQuantity())
                                .unitPrice(i.getUnitPrice())
                                .totalPrice(i.getTotalPrice())
                                .build())
                        .collect(Collectors.toList()))
                .build();
    }
}
