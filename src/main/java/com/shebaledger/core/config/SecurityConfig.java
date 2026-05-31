package com.shebaledger.core.config;

import com.shebaledger.core.security.IdentityBearerAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final IdentityBearerAuthenticationFilter bearerAuthenticationFilter;

    @Value("${cors.allowed-origins:http://localhost:3000,http://localhost:4200}")
    private String allowedOrigins;

    @Value("${cors.allowed-methods:GET,POST,PUT,PATCH,DELETE,OPTIONS}")
    private String allowedMethods;

    @Value("${cors.allowed-headers:*}")
    private String allowedHeaders;

    @Value("${cors.max-age:3600}")
    private long maxAge;

    public SecurityConfig(IdentityBearerAuthenticationFilter bearerAuthenticationFilter) {
        this.bearerAuthenticationFilter = bearerAuthenticationFilter;
    }

    @Bean
    public FilterRegistrationBean<IdentityBearerAuthenticationFilter> identityBearerFilterRegistration() {
        FilterRegistrationBean<IdentityBearerAuthenticationFilter> reg =
                new FilterRegistrationBean<>(bearerAuthenticationFilter);
        reg.setEnabled(false);
        return reg;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // ── CSRF: disabled — stateless JWT API ──────────────────────────
            .csrf(AbstractHttpConfigurer::disable)

            // ── CORS ────────────────────────────────────────────────────────
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // ── HTTP Security Headers ────────────────────────────────────────
            .headers(headers -> headers
                    .httpStrictTransportSecurity(hsts -> hsts
                            .maxAgeInSeconds(31_536_000)
                            .includeSubDomains(true)
                            .preload(true))
                    .frameOptions(frame -> frame.deny())
                    .contentTypeOptions(Customizer.withDefaults())
                    .contentSecurityPolicy(csp -> csp.policyDirectives(
                            "default-src 'self'; " +
                            "script-src 'self'; " +
                            "style-src 'self' 'unsafe-inline'; " +
                            "img-src 'self' data:; " +
                            "font-src 'self'; " +
                            "connect-src 'self'; " +
                            "frame-ancestors 'none'; " +
                            "base-uri 'self'; " +
                            "form-action 'self'"))
                    .referrerPolicy(rp -> rp.policy(
                            ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                    .permissionsPolicyHeader(pp -> pp.policy(
                            "geolocation=(), microphone=(), camera=(), " +
                            "payment=(), usb=(), magnetometer=(), gyroscope=()"))
            )

            // ── Session: stateless JWT only ──────────────────────────────────
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // ── Auth error handlers ──────────────────────────────────────────
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint())
                .accessDeniedHandler(new BearerTokenAccessDeniedHandler()))

            // ── URL authorisation rules ──────────────────────────────────────
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/api-docs/**", "/api-docs",
                    "/swagger-ui/**", "/swagger-ui.html",
                    "/v1/api-docs", "/v1/api-docs/**",
                    "/v1/swagger-ui/**", "/v1/swagger-ui.html",
                    "/actuator/health", "/actuator/info"
                ).permitAll()
                .requestMatchers(HttpMethod.POST, "/v1/auth/token").permitAll()
                .requestMatchers(HttpMethod.POST,
                    "/communication/ussd/callback",
                    "/v1/communication/ussd/callback").permitAll()
                .requestMatchers("/v1/chatbot/**").permitAll()
                .anyRequest().authenticated())

            // ── Identity-server bearer token authentication ───────────────────
            .addFilterBefore(bearerAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        boolean hasWildcard = origins.stream().anyMatch(o -> o.contains("*"));
        if (hasWildcard) {
            config.setAllowedOriginPatterns(origins);
        } else {
            config.setAllowedOrigins(origins);
        }

        config.setAllowedMethods(Arrays.stream(allowedMethods.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList());

        List<String> defaultAuthHeaders = List.of(
                "Authorization", "X-Identity-Token", "X-Forwarded-Authorization",
                "Content-Type", "Accept");
        if ("*".equals(allowedHeaders.trim())) {
            config.setAllowedHeaders(List.of("*"));
        } else {
            List<String> headers = Arrays.stream(allowedHeaders.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
            for (String h : defaultAuthHeaders) {
                if (!headers.contains(h)) headers.add(h);
            }
            config.setAllowedHeaders(headers);
        }

        config.setAllowCredentials(!hasWildcard);
        config.setMaxAge(maxAge);
        config.setExposedHeaders(List.of("Authorization", "WWW-Authenticate"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}