package com.commerceflow.payment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {

    private Long id;
    private Long orderId;
    private Long userId;
    private BigDecimal amount;
    private String currency;
    private String status;
    private String provider;
    private String providerTxnId;
    private String errorCode;
    private String errorMessage;

    @JsonProperty("processed_at")
    private LocalDateTime processedAt;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;
}
