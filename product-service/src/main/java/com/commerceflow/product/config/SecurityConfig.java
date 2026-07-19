package com.commerceflow.product.config;

import com.commerceflow.product.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Product-service security configuration.
 *
 * <p>Defines its own {@link SecurityFilterChain} bean, which causes
 * common-lib's permissive {@code ResourceSecurityConfig} to back off
 * (it is {@code @ConditionalOnMissingBean}). This allows product-service to
 * enforce role-based access on top of the gateway.
 *
 * <p>Model:
 * <ul>
 *   <li><b>Read endpoints</b> (GET on products/categories/brands and their
 *       sub-resources) are public — they match the gateway's open-endpoint
 *       list, so customers can browse without a token.</li>
 *   <li><b>Write endpoints</b> (POST/PUT/DELETE) require authentication and are
 *       further restricted by {@code @PreAuthorize} on the controllers to
 *       ADMIN/SELLER roles.</li>
 *   <li>Stateless + CSRF disabled (token-based, no sessions).</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Public catalog reads (mirror the gateway's open-endpoint list)
                .requestMatchers(HttpMethod.GET,
                        "/products", "/products/**",
                        "/categories", "/categories/**",
                        "/brands", "/brands/**").permitAll()
                .requestMatchers("/actuator/**").permitAll()
                // Everything else (writes) requires an authenticated identity;
                // role granularity is enforced via @PreAuthorize on controllers.
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
