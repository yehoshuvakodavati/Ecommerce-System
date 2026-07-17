package com.commerceflow.common.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Default security configuration for downstream (non-auth) services.
 *
 * <p>These services sit behind the API Gateway, which validates the JWT and
 * forwards the authenticated user as {@code X-User-Id} / {@code X-User-Email}
 * / {@code X-User-Role} headers. Downstream services trust those headers (see
 * {@link com.commerceflow.common.security.AuthenticatedUser}) and therefore
 * permit all inbound requests — enforcement happens at the gateway.
 *
 * <p>Only active when the application has not defined its own
 * {@link SecurityFilterChain} bean (e.g. auth-service defines its own
 * {@code SecurityConfig} with JWT validation, so this backs off).
 */
@Configuration
@EnableWebSecurity
public class ResourceSecurityConfig {

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain resourceFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable);
        return http.build();
    }
}

