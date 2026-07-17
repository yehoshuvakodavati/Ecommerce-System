package com.commerceflow.payment.controller;

import com.commerceflow.common.dto.ApiResponse;
import com.commerceflow.payment.dto.AddPaymentMethodRequest;
import com.commerceflow.payment.dto.PaymentMethodResponse;
import com.commerceflow.payment.dto.PaymentResponse;
import com.commerceflow.payment.security.UserContextResolver;
import com.commerceflow.payment.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final UserContextResolver userContextResolver;

    @PostMapping("/methods")
    public ResponseEntity<ApiResponse<PaymentMethodResponse>> addPaymentMethod(
            @Valid @RequestBody AddPaymentMethodRequest request,
            HttpServletRequest httpRequest) {
        Long userId = userContextResolver.requireUserId(httpRequest);
        log.info("Add payment method for userId={}", userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(paymentService.addPaymentMethod(userId, request), "Payment method added"));
    }

    @GetMapping("/methods")
    public ResponseEntity<ApiResponse<List<PaymentMethodResponse>>> getPaymentMethods(HttpServletRequest httpRequest) {
        Long userId = userContextResolver.requireUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPaymentMethods(userId)));
    }

    @DeleteMapping("/methods/{id}")
    public ResponseEntity<ApiResponse<Void>> deletePaymentMethod(
            @PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = userContextResolver.requireUserId(httpRequest);
        paymentService.deletePaymentMethod(userId, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Payment method removed"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPayment(id)));
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentByOrder(@PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPaymentByOrder(orderId)));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getUserPayments(HttpServletRequest httpRequest) {
        Long userId = userContextResolver.requireUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(paymentService.getUserPayments(userId)));
    }
}
