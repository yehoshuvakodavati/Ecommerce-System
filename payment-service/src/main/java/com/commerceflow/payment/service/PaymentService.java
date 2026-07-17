package com.commerceflow.payment.service;

import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.payment.dto.AddPaymentMethodRequest;
import com.commerceflow.payment.dto.PaymentMethodResponse;
import com.commerceflow.payment.dto.PaymentResponse;
import com.commerceflow.payment.entity.Payment;
import com.commerceflow.payment.entity.PaymentMethod;
import com.commerceflow.payment.entity.Transaction;
import com.commerceflow.payment.kafka.PaymentEventProducer;
import com.commerceflow.payment.provider.MockPaymentProvider;
import com.commerceflow.payment.provider.ProviderResult;
import com.commerceflow.payment.repository.PaymentMethodRepository;
import com.commerceflow.payment.repository.PaymentRepository;
import com.commerceflow.payment.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Payment processing. The saga-driven path is {@link #processPaymentRequest}:
 * invoked when a {@code payment-requested} event arrives, it creates a
 * {@link Payment} row, calls the provider, records a {@link Transaction},
 * and publishes the outcome so the order saga can continue.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentMethodRepository methodRepository;
    private final TransactionRepository transactionRepository;
    private final PaymentEventProducer eventProducer;
    private final MockPaymentProvider provider;

    // ===================== Saga-driven processing =====================

    @Transactional
    public void processPaymentRequest(Long orderId, Long userId, BigDecimal amount, String currency) {
        log.info("Processing payment request: orderId={}, userId={}, amount={} {}",
                orderId, userId, amount, currency);

        Payment payment = Payment.builder()
                .userId(userId)
                .orderId(orderId)
                .amount(amount)
                .currency(currency != null ? currency : "USD")
                .status(Payment.PaymentStatus.PROCESSING)
                .provider(provider.getProviderName())
                .build();
        payment = paymentRepository.save(payment);

        ProviderResult result = provider.authorize(payment.getId(), amount, payment.getCurrency());

        if (result.success()) {
            payment.setStatus(Payment.PaymentStatus.COMPLETED);
            payment.setProviderTxnId(result.providerTxnId());
            payment.setProcessedAt(LocalDateTime.now());
            paymentRepository.save(payment);
            recordTransaction(payment, Transaction.TransactionType.AUTHORIZE, "COMPLETED", result.providerTxnId());
            eventProducer.publishPaymentSuccess(payment);
            log.info("Payment completed: paymentId={}, orderId={}", payment.getId(), orderId);
        } else {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            payment.setErrorCode(result.errorCode());
            payment.setErrorMessage(result.errorMessage());
            payment.setProcessedAt(LocalDateTime.now());
            paymentRepository.save(payment);
            recordTransaction(payment, Transaction.TransactionType.AUTHORIZE, "FAILED", null);
            eventProducer.publishPaymentFailed(payment);
            log.warn("Payment failed: paymentId={}, orderId={}, code={}",
                    payment.getId(), orderId, result.errorCode());
        }
    }

    private void recordTransaction(Payment payment, Transaction.TransactionType type,
                                   String status, String providerTxnId) {
        Transaction txn = Transaction.builder()
                .paymentId(payment.getId())
                .type(type)
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(status)
                .providerTxnId(providerTxnId)
                .build();
        transactionRepository.save(txn);
    }

    // ===================== Reads =====================

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> BusinessException.notFound("Payment", paymentId));
        return mapToResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrder(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> BusinessException.notFound("Payment", "orderId=" + orderId));
        return mapToResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getUserPayments(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ===================== Payment methods =====================

    @Transactional
    public PaymentMethodResponse addPaymentMethod(Long userId, AddPaymentMethodRequest request) {
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            methodRepository.findByUserIdAndIsDefaultTrue(userId)
                    .ifPresent(existing -> { existing.setIsDefault(false); methodRepository.save(existing); });
        }
        PaymentMethod method = PaymentMethod.builder()
                .userId(userId)
                .type(parseType(request.getType()))
                .provider(request.getProvider())
                .lastFour(request.getLastFour())
                .expiryMonth(request.getExpiryMonth())
                .expiryYear(request.getExpiryYear())
                .cardBrand(request.getCardBrand())
                .billingName(request.getBillingName())
                .isDefault(request.getIsDefault() != null ? request.getIsDefault() : false)
                .isActive(true)
                .build();
        method = methodRepository.save(method);
        log.info("Added payment method: id={}, userId={}", method.getId(), userId);
        return mapToMethodResponse(method);
    }

    @Transactional(readOnly = true)
    public List<PaymentMethodResponse> getPaymentMethods(Long userId) {
        return methodRepository.findByUserIdAndIsActiveTrue(userId).stream()
                .map(this::mapToMethodResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deletePaymentMethod(Long userId, Long methodId) {
        PaymentMethod method = methodRepository.findById(methodId)
                .orElseThrow(() -> BusinessException.notFound("PaymentMethod", methodId));
        if (!method.getUserId().equals(userId)) {
            throw BusinessException.forbidden("Payment method does not belong to you");
        }
        method.setIsActive(false);
        methodRepository.save(method);
        log.info("Deactivated payment method: id={}", methodId);
    }

    private PaymentMethod.PaymentMethodType parseType(String type) {
        if (type == null) return PaymentMethod.PaymentMethodType.CREDIT_CARD;
        try {
            return PaymentMethod.PaymentMethodType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw BusinessException.badRequest("Unknown payment method type: " + type);
        }
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus().name())
                .provider(payment.getProvider())
                .providerTxnId(payment.getProviderTxnId())
                .errorCode(payment.getErrorCode())
                .errorMessage(payment.getErrorMessage())
                .processedAt(payment.getProcessedAt())
                .createdAt(payment.getCreatedAt())
                .build();
    }

    private PaymentMethodResponse mapToMethodResponse(PaymentMethod method) {
        return PaymentMethodResponse.builder()
                .id(method.getId())
                .type(method.getType().name())
                .provider(method.getProvider())
                .lastFour(method.getLastFour())
                .expiryMonth(method.getExpiryMonth())
                .expiryYear(method.getExpiryYear())
                .cardBrand(method.getCardBrand())
                .billingName(method.getBillingName())
                .isDefault(method.getIsDefault())
                .isActive(method.getIsActive())
                .build();
    }
}
