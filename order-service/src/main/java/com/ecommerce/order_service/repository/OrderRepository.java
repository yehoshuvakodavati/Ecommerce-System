package com.ecommerce.order_service.repository;

import com.ecommerce.order_service.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNumber(String orderNumber);

    Page<Order> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @Query("SELECT o FROM Order o WHERE o.status = :status ORDER BY o.createdAt DESC")
    Page<Order> findByStatus(@Param("status") Order.OrderStatus status, Pageable pageable);

    @Modifying
    @Query("UPDATE Order o SET o.status = :status, o.updatedAt = :now WHERE o.id = :orderId")
    int updateStatus(@Param("orderId") Long orderId,
                     @Param("status") Order.OrderStatus status,
                     @Param("now") LocalDateTime now);

    @Modifying
    @Query("UPDATE Order o SET o.status = 'CANCELLED', o.cancelledAt = :now, o.cancelReason = :reason WHERE o.id = :orderId")
    int cancelOrder(@Param("orderId") Long orderId,
                    @Param("reason") String reason,
                    @Param("now") LocalDateTime now);
}
