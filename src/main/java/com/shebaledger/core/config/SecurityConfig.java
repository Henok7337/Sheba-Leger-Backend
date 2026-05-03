package com.shebaledger.core.config;

import com.shebaledger.core.security.IdentityBearerAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.Arrays;
import java.util.List;

/**
 * Security Configuration for OAuth 2.1 Resource Server.
 * 
 * CORS SECURITY: Allowed origins are externalized via application.yml and restricted
 * to only whitelisted domains. This prevents CSRF attacks and credential theft.
 */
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

    /* ------------------------------------------------------------------ */
    /*  Main filter chain                                                   */
    /* ------------------------------------------------------------------ */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint())
                        .accessDeniedHandler(new BearerTokenAccessDeniedHandler()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api-docs/**", "/api-docs",
                                "/swagger-ui/**", "/swagger-ui.html",
                                "/v1/api-docs", "/v1/api-docs/**",
                                "/v1/swagger-ui/**", "/v1/swagger-ui.html",
                                "/actuator/health", "/actuator/info"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST, "/v1/auth/token").permitAll()
                        .requestMatchers(HttpMethod.POST, "/communication/ussd/callback", "/v1/communication/ussd/callback").permitAll()
                        // All other API endpoints MUST be authenticated via Identity Server
                        .anyRequest().authenticated())
                .addFilterBefore(bearerAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /* ------------------------------------------------------------------ */
    /*  CORS Configuration (externalized and secure)                       */
    /* ------------------------------------------------------------------ */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        
        // Parse comma-separated allowed origins from configuration
        List<String> origins = Arrays.asList(allowedOrigins.split(","));
        config.setAllowedOrigins(origins);
        
        // Parse methods
        List<String> methods = Arrays.asList(allowedMethods.split(","));
        config.setAllowedMethods(methods);
        
        // Parse headers
        if ("*".equals(allowedHeaders.trim())) {
            config.setAllowedHeaders(List.of("*"));
        } else {
            config.setAllowedHeaders(Arrays.asList(allowedHeaders.split(",")));
        }
        
        // Do NOT allow credentials globally with "*" origins
        // Only allow credentials if origins are explicitly restricted (not wildcards)
        boolean hasWildcardOrigins = origins.stream().anyMatch(o -> o.contains("*"));
        config.setAllowCredentials(!hasWildcardOrigins);
        
        config.setMaxAge(maxAge);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SecurityConfig(final IdentityBearerAuthenticationFilter bearerAuthenticationFilter) {
        this.bearerAuthenticationFilter = bearerAuthenticationFilter;
    }
}
