package com.commerceflow.payment.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddPaymentMethodRequest {

    private String type = "CREDIT_CARD";

    @NotBlank(message = "Provider is required")
    private String provider;

    private String lastFour;
    private Integer expiryMonth;
    private Integer expiryYear;
    private String cardBrand;
    private String billingName;
    private Boolean isDefault = false;
}
