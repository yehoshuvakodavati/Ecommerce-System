package com.commerceflow.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private Long id;
    private String email;

    @JsonProperty("first_name")
    private String firstName;

    @JsonProperty("last_name")
    private String lastName;

    private String phone;

    @JsonProperty("is_active")
    private Boolean isActive;

    @JsonProperty("is_email_verified")
    private Boolean isEmailVerified;

    private Set<String> roles;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    @JsonProperty("last_login_at")
    private LocalDateTime lastLoginAt;
}
