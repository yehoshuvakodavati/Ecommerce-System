package com.commerceflow.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentMethodResponse {

    private Long id;
    private String type;
    private String provider;
    private String lastFour;
    private Integer expiryMonth;
    private Integer expiryYear;
    private String cardBrand;
    private String billingName;
    private Boolean isDefault;
    private Boolean isActive;
}
