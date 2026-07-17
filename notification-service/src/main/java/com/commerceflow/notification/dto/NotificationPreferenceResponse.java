package com.commerceflow.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPreferenceResponse {

    private Long userId;
    private Boolean emailOrderUpdates;
    private Boolean emailPromotions;
    private Boolean emailSecurity;
    private Boolean pushAll;
}
