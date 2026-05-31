package com.shebaledger.core.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
public class IdentityBearerAuthenticationFilter extends OncePerRequestFilter {
    private static final String FORWARDED_AUTHORIZATION = "X-Forwarded-Authorization";
    private static final String IDENTITY_TOKEN_HEADER = "X-Identity-Token";

    private final IdentityOpaqueTokenIntrospector introspector;

    public IdentityBearerAuthenticationFilter(IdentityOpaqueTokenIntrospector introspector) {
        this.introspector = introspector;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = extractBearerToken(request);

        if (!StringUtils.hasText(token)) {
            SecurityContextHolder.clearContext();
            filterChain.doFilter(request, response);
            return;
        }

        try {
            OAuth2AuthenticatedPrincipal principal = introspector.introspect(token);

            Map<String, Object> claims = new LinkedHashMap<>(principal.getAttributes());

            // Spring Security Jwt requires timestamp claims to be Instant, not Date or Number.
            // Sanitize all known timestamp claim keys before building the Jwt object.
            sanitizeTimestampClaims(claims);

            Instant issuedAt  = toInstant(claims.get(JwtClaimNames.IAT));
            Instant expiresAt = toInstant(claims.get(JwtClaimNames.EXP));

            Jwt.Builder jwtBuilder = Jwt.withTokenValue(token)
                    .header("alg", "RS256")
                    .claims(existingClaims -> existingClaims.putAll(claims));

            if (issuedAt != null) {
                jwtBuilder.issuedAt(issuedAt);
            }
            if (expiresAt != null) {
                jwtBuilder.expiresAt(expiresAt);
            }

            Jwt jwt = jwtBuilder.build();
            JwtAuthenticationToken authentication = new JwtAuthenticationToken(jwt, principal.getAuthorities(), principal.getName());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            SecurityContextHolder.clearContext();
            response.setContentType("application/json");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            String errorCode = "invalid_token";
            String message = ex.getMessage() != null ? ex.getMessage() : "Authentication failed";
            if (ex instanceof OAuth2AuthenticationException oex) {
                if (oex.getError() != null) {
                    if ("temporarily_unavailable".equals(oex.getError().getErrorCode())) {
                        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                        errorCode = "temporarily_unavailable";
                    }
                    if (oex.getError().getDescription() != null) {
                        message = oex.getError().getDescription();
                    }
                }
            }
            response.getWriter().write("{\"error\":\"" + errorCode + "\",\"message\":\"" + message.replace("\"", "'") + "\"}");
            response.getWriter().flush();
        }
    }

    private static String extractBearerToken(HttpServletRequest request) {
        String token = extractTokenFromHeader(request.getHeader(HttpHeaders.AUTHORIZATION));
        if (StringUtils.hasText(token)) {
            return token;
        }

        token = extractTokenFromHeader(request.getHeader(FORWARDED_AUTHORIZATION));
        if (StringUtils.hasText(token)) {
            return token;
        }

        // Some internal hops send the raw JWT without the Bearer prefix.
        String identityToken = request.getHeader(IDENTITY_TOKEN_HEADER);
        return StringUtils.hasText(identityToken) ? identityToken.trim() : null;
    }

    private static String extractTokenFromHeader(String headerValue) {
        if (!StringUtils.hasText(headerValue)) {
            return null;
        }

        String value = headerValue.trim();
        if (!value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }

        String token = value.substring(7).trim();
        return StringUtils.hasText(token) ? token : null;
    }

    // Keys that Spring Security validates must be Instant.
    private static final Set<String> TIMESTAMP_CLAIM_KEYS = Set.of(
            JwtClaimNames.IAT, JwtClaimNames.EXP, JwtClaimNames.NBF
    );

    /**
     * Convert any Date / Number / String timestamp claims to {@link Instant} so that
     * Spring Security's Jwt builder does not throw
     * "timestamps must be of type Instant".
     */
    private static void sanitizeTimestampClaims(Map<String, Object> claims) {
        for (String key : TIMESTAMP_CLAIM_KEYS) {
            Object val = claims.get(key);
            if (val == null) continue;
            Instant instant = toInstant(val);
            if (instant != null) {
                claims.put(key, instant);
            } else {
                // Remove unparseable timestamp to avoid builder rejection.
                claims.remove(key);
            }
        }
    }

    private static Instant toInstant(Object value) {
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof Date date) {
            return date.toInstant();
        }
        if (value instanceof Number n) {
            return Instant.ofEpochSecond(n.longValue());
        }
        if (value instanceof String s && !s.isBlank()) {
            try {
                return Instant.ofEpochSecond(Long.parseLong(s));
            } catch (NumberFormatException ignored) {
                // try ISO-8601 next
            }
            try {
                return Instant.parse(s);
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }
}

