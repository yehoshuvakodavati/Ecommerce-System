package com.commerceflow.cart.repository;

import com.commerceflow.cart.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {

    Optional<Cart> findByUserIdAndStatus(Long userId, Cart.CartStatus status);

    Optional<Cart> findBySessionIdAndStatus(String sessionId, Cart.CartStatus status);
}
