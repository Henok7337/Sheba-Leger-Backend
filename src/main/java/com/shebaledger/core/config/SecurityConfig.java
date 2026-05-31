package com.shebaledger.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.security.IdentityBearerAuthenticationFilter;
import com.shebaledger.core.security.RateLimitingFilter;
import com.shebaledger.core.security.SecurityMetricsService;
import com.shebaledger.core.security.ThreatDetectionFilter;
import com.shebaledger.core.service.AuditService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.core.env.Environment;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final IdentityBearerAuthenticationFilter bearerAuthenticationFilter;
    private final SecurityMetricsService securityMetrics;
    private final AuditService           auditService;
    private final ObjectMapper           objectMapper;
    private final Environment             environment;

    @Value("${cors.allowed-origins:http://localhost:3000,http://localhost:4200}")
    private String allowedOrigins;

    @Value("${cors.allowed-methods:GET,POST,PUT,PATCH,DELETE,OPTIONS}")
    private String allowedMethods;

    @Value("${cors.allowed-headers:*}")
    private String allowedHeaders;

    @Value("${cors.max-age:3600}")
    private long maxAge;

    /* ------------------------------------------------------------------ */
    /*  Filter beans (not @Component so we fully control instantiation)    */
    /* ------------------------------------------------------------------ */

    @Bean
    public RateLimitingFilter rateLimitingFilter() {
        return new RateLimitingFilter(securityMetrics, auditService, objectMapper);
    }

    @Bean
    public ThreatDetectionFilter threatDetectionFilter() {
        // Threat detection has been disabled/removed. Return a placeholder
        // instance to keep bean wiring simple (the class is a no-op).
        return new ThreatDetectionFilter();
    }

    /* ------------------------------------------------------------------ */
    /*  Main filter chain                                                   */
    /* ------------------------------------------------------------------ */

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        boolean isTestProfile = Arrays.stream(environment.getActiveProfiles()).anyMatch(p -> "test".equalsIgnoreCase(p));

        http
            // ── CSRF: disabled — stateless JWT API ──────────────────────────
            .csrf(AbstractHttpConfigurer::disable)

            // ── CORS ────────────────────────────────────────────────────────
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // ── HTTP Security Headers ────────────────────────────────────────
            .headers(headers -> headers
                    // HSTS: browser must use HTTPS for 1 year, incl. sub-domains
                    .httpStrictTransportSecurity(hsts -> hsts
                            .maxAgeInSeconds(31_536_000)
                            .includeSubDomains(true)
                            .preload(true))
                    // Deny framing entirely (clickjacking prevention)
                    .frameOptions(frame -> frame.deny())
                    // Prevent MIME-type sniffing
                    .contentTypeOptions(Customizer.withDefaults())
                    // Content Security Policy — restrictive baseline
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
                    // Referrer policy — don't leak full URL in cross-origin requests
                    .referrerPolicy(rp -> rp.policy(
                            ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)).permissionsPolicyHeader(pp -> pp.policy(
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

            // ── Custom filters (outermost → innermost) ───────────────────────
            ;

        // In test profile we avoid adding rate-limiting and threat-detection
        // filters to prevent tests from being blocked. Always ensure the
        // bearer authentication filter is present.
        if (!isTestProfile) {
            http.addFilterBefore(rateLimitingFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(bearerAuthenticationFilter, RateLimitingFilter.class);
        } else {
            http.addFilterBefore(bearerAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        }

        return http.build();
    }

    /* ------------------------------------------------------------------ */
    /*  CORS — externalized and secure                                     */
    /* ------------------------------------------------------------------ */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        // Support explicit origins and origin patterns (wildcards). When a wildcard
        // is present we register it via allowedOriginPatterns so browsers are able
        // to send credentials when matching origins are provided by the request.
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

        // Ensure common auth-related headers are allowed by default so preflight
        // requests that include Authorization or custom identity headers succeed.
        List<String> defaultAuthHeaders = List.of("Authorization", "X-Identity-Token", "X-Forwarded-Authorization", "Content-Type", "Accept");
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

        // Credentials allowed when origins are explicit; if wildcard patterns are
        // used browsers will only allow credentials if the server echoes an exact
        // origin value (Spring handles this when allowedOriginPatterns is set).
        config.setAllowCredentials(!hasWildcard);
        config.setMaxAge(maxAge);

        // Expose Authorization related headers to the browser if needed
        config.setExposedHeaders(List.of("Authorization", "WWW-Authenticate"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    public SecurityConfig(IdentityBearerAuthenticationFilter bearerAuthenticationFilter,
                          SecurityMetricsService securityMetrics,
                          AuditService auditService,
                          ObjectMapper objectMapper,
                          Environment environment) {
        this.bearerAuthenticationFilter = bearerAuthenticationFilter;
        this.securityMetrics            = securityMetrics;
        this.auditService               = auditService;
        this.objectMapper               = objectMapper;
        this.environment                = environment;
    }
}