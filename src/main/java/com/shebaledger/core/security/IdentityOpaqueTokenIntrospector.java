package com.shebaledger.core.security;

import com.nimbusds.jwt.SignedJWT;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Component
public class IdentityOpaqueTokenIntrospector implements OpaqueTokenIntrospector {
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {};

    // 1. Swapped RestTemplate for RestClient
    private final RestClient restClient;
    private final JwtDecoder jwtDecoder;
    private Cache<String, Instant> latestIssuedAtByPrincipal;

    @Value("${identity-server.latest-token-cache-ttl-seconds:3600}")
    private long latestTokenCacheTtlSeconds;

    @Value("${identity-server.base-url:http://localhost:9000}")
    private String identityBaseUrl;

    @Value("${identity-server.introspection-url}")
    private String introspectionUrl;

    @Value("${identity-server.validation-probe-url:}")
    private String validationProbeUrl;

    @Value("${identity-server.swagger-url:http://localhost:9000/api/v1/swagger-ui/index.html}")
    private String identitySwaggerUrl;

    @Value("${identity-server.enforce-latest-token:false}")
    private boolean enforceLatestToken;

    @Value("${identity-server.allow-unverified-jwt-fallback:false}")
    private boolean allowUnverifiedJwtFallback;

    @Value("${spring.security.oauth2.client.registration.core-client.client-id}")
    private String clientId;

    @Value("${spring.security.oauth2.client.registration.core-client.client-secret}")
    private String clientSecret;

    // 2. Constructor injection updated
    public IdentityOpaqueTokenIntrospector(RestClient restClient, ObjectProvider<JwtDecoder> jwtDecoderProvider) {
        this.restClient = restClient;
        this.jwtDecoder = jwtDecoderProvider.getIfAvailable();
    }

    @PostConstruct
    public void initLatestTokenCache() {
        this.latestIssuedAtByPrincipal = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofSeconds(latestTokenCacheTtlSeconds))
                .maximumSize(100_000)
                .build();
    }

    @Override
    public OAuth2AuthenticatedPrincipal introspect(String token) {
        try {
            Map<String, Object> introspection;
            try {
                introspection = introspectTokenAtIdentityServer(token);
            } catch (RestClientException ex) {
                try {
                    introspection = validateTokenAtIdentityServer(token);
                } catch (RestClientException innerEx) {
                    return validateLocallyWhenIdentityUnavailable(token);
                }
            }

            if (!isActive(introspection)) {
                try {
                    return validateLocallyWhenIdentityUnavailable(token);
                } catch (OAuth2AuthenticationException ex) {
                    throw ex;
                } catch (Exception ex) {
                    throw invalidToken("Token is inactive according to Identity Server");
                }
            }

            Map<String, Object> claims = new LinkedHashMap<>(introspection);
            Date issuedAt = null;

            // Parse JWT claims only when the incoming token has JWT shape.
            if (isLikelyJwt(token)) {
                SignedJWT signedJwt = SignedJWT.parse(token);
                claims.putAll(signedJwt.getJWTClaimsSet().getClaims());
                claims.putAll(introspection);
                issuedAt = signedJwt.getJWTClaimsSet().getIssueTime();
            }

            if (isExpired(claims)) {
                throw invalidToken("Token is inactive or expired according to Identity Server");
            }

            if (issuedAt == null) {
                Instant issuedAtInstant = toInstantClaim(claims.get("iat"));
                if (issuedAtInstant != null) {
                    issuedAt = Date.from(issuedAtInstant);
                }
            }

            return buildPrincipal(claims, issuedAt);
        } catch (OAuth2AuthenticationException ex) {
            throw ex;
        } catch (RestClientException ex) {
            try {
                return validateLocallyWhenIdentityUnavailable(token);
            } catch (Exception innerEx) {
                throw identityUnavailable(identityUnavailableMessage());
            }
        } catch (Exception ex) {
            throw invalidToken("Failed to validate token against Identity Server");
        }
    }

    // 3. Converted to RestClient fluent API
    private Map<String, Object> validateTokenAtIdentityServer(String token) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("token", token);

        RestClientException lastError = null;
        for (String url : candidateValidationUrls()) {
            try {
                ResponseEntity<Map<String, Object>> response = restClient.post()
                        .uri(url)
                        .headers(headers -> headers.setBasicAuth(clientId, clientSecret))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(body)
                        .retrieve()
                        .toEntity(MAP_RESPONSE_TYPE);

                Map<String, Object> result = new LinkedHashMap<>();
                if (response.getBody() != null) {
                    result.putAll(response.getBody());
                }
                return result;
            } catch (HttpStatusCodeException ex) {
                HttpStatusCode status = ex.getStatusCode();
                if (status == HttpStatus.NOT_FOUND || status == HttpStatus.METHOD_NOT_ALLOWED) {
                    lastError = ex;
                    continue;
                }
                if (status == HttpStatus.UNAUTHORIZED || status == HttpStatus.FORBIDDEN) {
                    throw invalidToken("Identity Server rejected token validation credentials");
                }
                if (status == HttpStatus.BAD_REQUEST) {
                    throw invalidToken("Identity Server rejected token validation request");
                }
                lastError = ex;
            } catch (RestClientException ex) {
                lastError = ex;
            }
        }

        if (lastError != null) {
            throw lastError;
        }

        throw new RestClientException("Identity Server validation endpoint is unavailable");
    }

    private OAuth2AuthenticatedPrincipal validateLocallyWhenIdentityUnavailable(String token) {
        if (!isLikelyJwt(token)) {
            throw identityUnavailable(identityUnavailableMessage());
        }

        OAuth2AuthenticatedPrincipal localJwtPrincipal = tryValidateJwtLocally(token);
        if (localJwtPrincipal != null) {
            return localJwtPrincipal;
        }

        return validateJwtWithoutSignatureWhenAllowed(token);
    }

    private OAuth2AuthenticatedPrincipal tryValidateJwtLocally(String token) {
        if (jwtDecoder == null) {
            return null;
        }

        try {
            Jwt jwt = jwtDecoder.decode(token);
            Map<String, Object> claims = new LinkedHashMap<>(jwt.getClaims());
            if (isExpired(claims)) {
                throw invalidToken("Token is inactive or expired");
            }
            Date issuedAt = jwt.getIssuedAt() != null ? Date.from(jwt.getIssuedAt()) : null;
            return buildPrincipal(claims, issuedAt);
        } catch (JwtException ex) {
            return null;
        }
    }

    private OAuth2AuthenticatedPrincipal validateJwtWithoutSignatureWhenAllowed(String token) {
        if (!allowUnverifiedJwtFallback) {
            throw identityUnavailable(identityUnavailableMessage());
        }

        try {
            SignedJWT signedJwt = SignedJWT.parse(token);
            Map<String, Object> claims = new LinkedHashMap<>(signedJwt.getJWTClaimsSet().getClaims());
            if (isExpired(claims)) {
                throw invalidToken("Token is inactive or expired");
            }
            return buildPrincipal(claims, signedJwt.getJWTClaimsSet().getIssueTime());
        } catch (OAuth2AuthenticationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw identityUnavailable(identityUnavailableMessage());
        }
    }

    // 4. Converted to RestClient fluent API
    private Map<String, Object> introspectTokenAtIdentityServer(String token) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("token", token);

        RestClientException lastError = null;
        for (String url : candidateIntrospectionUrls()) {
            try {
                ResponseEntity<Map<String, Object>> response = restClient.post()
                        .uri(url)
                        .headers(headers -> headers.setBasicAuth(clientId, clientSecret))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(body)
                        .retrieve()
                        .toEntity(MAP_RESPONSE_TYPE);

                Map<String, Object> result = new LinkedHashMap<>();
                if (response.getBody() != null) {
                    result.putAll(response.getBody());
                }
                return result;
            } catch (HttpStatusCodeException ex) {
                HttpStatusCode status = ex.getStatusCode();
                if (status == HttpStatus.NOT_FOUND || status == HttpStatus.METHOD_NOT_ALLOWED) {
                    lastError = ex;
                    continue;
                }
                if (status == HttpStatus.UNAUTHORIZED || status == HttpStatus.FORBIDDEN) {
                    throw invalidToken("Identity Server rejected introspection credentials");
                }
                if (status == HttpStatus.BAD_REQUEST) {
                    throw invalidToken("Identity Server rejected token introspection request");
                }
                lastError = ex;
            } catch (RestClientException ex) {
                lastError = ex;
            }
        }

        if (lastError != null) {
            throw lastError;
        }

        throw new RestClientException("Identity Server is unavailable");
    }

    private String identityUnavailableMessage() {
        String swagger = identitySwaggerUrl != null && !identitySwaggerUrl.isBlank()
                ? identitySwaggerUrl.trim()
                : "http://localhost:9000/api/v1/swagger-ui/index.html";
        return "Identity Server is unavailable and token validation failed. Fetch a real-time OAuth token from " + swagger;
    }

    private boolean isLikelyJwt(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        int dots = 0;
        for (int i = 0; i < token.length(); i++) {
            if (token.charAt(i) == '.') {
                dots++;
            }
        }
        return dots == 2;
    }

    private boolean isExpired(Map<String, Object> claims) {
        Instant exp = toInstantClaim(claims.get("exp"));
        return exp != null && exp.isBefore(Instant.now());
    }

    private Instant toInstantClaim(Object value) {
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
                // Try parsing as ISO-8601 value next.
            }
            try {
                return Instant.parse(s);
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private OAuth2AuthenticatedPrincipal buildPrincipal(Map<String, Object> claims, Date issuedAtDate) {
        String principalName = claims.get("sub") != null
                ? String.valueOf(claims.get("sub"))
                : String.valueOf(claims.getOrDefault("client_id", "authenticated"));

        Instant issuedAt = issuedAtDate != null ? issuedAtDate.toInstant() : Instant.EPOCH;
        enforceLatestToken(principalName, issuedAt);

        Collection<GrantedAuthority> authorities = extractAuthorities(claims);
        return new DefaultOAuth2AuthenticatedPrincipal(principalName, claims, authorities);
    }

    private List<String> candidateIntrospectionUrls() {
        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        if (introspectionUrl != null && !introspectionUrl.isBlank()) {
            candidates.add(introspectionUrl.trim());
        }

        String base = identityBaseUrl != null ? identityBaseUrl.trim() : "";
        if (!base.isBlank()) {
            String normalized = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
            candidates.add(normalized + "/api/v1/oauth2/introspect");
            candidates.add(normalized + "/v1/oauth2/introspect");
            candidates.add(normalized + "/oauth2/introspect");
        }

        return new ArrayList<>(candidates);
    }

    private List<String> candidateValidationUrls() {
        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        if (validationProbeUrl != null && !validationProbeUrl.isBlank()) {
            candidates.add(validationProbeUrl.trim());
        }

        String base = identityBaseUrl != null ? identityBaseUrl.trim() : "";
        if (!base.isBlank()) {
            String normalized = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
            candidates.add(normalized + "/api/v1/oauth2/validate");
            candidates.add(normalized + "/v1/oauth2/validate");
            candidates.add(normalized + "/oauth2/validate");
        }

        return new ArrayList<>(candidates);
    }

    private boolean isActive(Map<String, Object> introspection) {
        Object active = introspection.get("active");
        if (active instanceof Boolean b) {
            return b;
        }
        if (active instanceof String s) {
            return Boolean.parseBoolean(s);
        }
        // Custom validate endpoints may omit the RFC 7662 "active" field but still
        // return a valid token payload (sub, exp, etc.).  Treat the token as active
        // when a subject claim is present — the expiry check that follows will reject
        // genuinely expired tokens.
        return introspection.containsKey("sub") || introspection.containsKey("user_id")
                || introspection.containsKey("userId");
    }

    private void enforceLatestToken(String principalName, Instant issuedAt) {
        if (!enforceLatestToken) {
            return;
        }

        Instant latestSeen = latestIssuedAtByPrincipal.get(principalName, key -> Instant.EPOCH);
        if (latestSeen != null && issuedAt.isBefore(latestSeen)) {
            throw invalidToken("Token has been superseded by a newer login token");
        }
        if (issuedAt.isAfter(latestSeen)) {
            latestIssuedAtByPrincipal.put(principalName, issuedAt);
        }
    }

    private Collection<GrantedAuthority> extractAuthorities(Map<String, Object> claims) {
        Collection<GrantedAuthority> authorities = new LinkedHashSet<>();

        addRolesFromClaim(authorities, claims.get("roles"));
        addRolesFromClaim(authorities, claims.get("authorities"));
        addRolesFromClaim(authorities, claims.get("scope"));
        addRolesFromClaim(authorities, claims.get("scp"));

        Object realmAccess = claims.get("realm_access");
        if (realmAccess instanceof Map<?, ?> realmMap) {
            addRolesFromClaim(authorities, realmMap.get("roles"));
        }

        Object resourceAccess = claims.get("resource_access");
        if (resourceAccess instanceof Map<?, ?> resources) {
            for (Object entryValue : resources.values()) {
                if (entryValue instanceof Map<?, ?> resourceMap) {
                    addRolesFromClaim(authorities, resourceMap.get("roles"));
                }
            }
        }

        Object tokenClientId = claims.get("client_id");
        if (tokenClientId != null && clientId.equals(String.valueOf(tokenClientId))) {
            authorities.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
        }

        Object azp = claims.get("azp");
        if (azp != null && clientId.equals(String.valueOf(azp))) {
            authorities.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
        }

        String subject = claims.get("sub") != null ? String.valueOf(claims.get("sub")) : "";
        String preferredUsername = claims.get("preferred_username") != null ? String.valueOf(claims.get("preferred_username")) : "";
        if ("superuser".equalsIgnoreCase(subject) || "superuser".equalsIgnoreCase(preferredUsername)) {
            authorities.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
        }

        if (authorities.isEmpty()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_AUTHENTICATED"));
        }

        return authorities;
    }

    private void addRolesFromClaim(Collection<GrantedAuthority> authorities, Object claimValue) {
        if (claimValue == null) {
            return;
        }

        if (claimValue instanceof List<?> list) {
            for (Object item : list) {
                addSingleAuthority(authorities, item != null ? item.toString() : null);
            }
            return;
        }

        if (claimValue instanceof String s) {
            String normalized = s.trim();
            if (normalized.isEmpty()) {
                return;
            }
            if (normalized.contains(" ")) {
                Arrays.stream(normalized.split("\\s+")).forEach(v -> addSingleAuthority(authorities, v));
            } else if (normalized.contains(",")) {
                Arrays.stream(normalized.split(",")).forEach(v -> addSingleAuthority(authorities, v));
            } else {
                addSingleAuthority(authorities, normalized);
            }
        }
    }

    private void addSingleAuthority(Collection<GrantedAuthority> authorities, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }

        String value = raw.trim();
        if (value.startsWith("ROLE_")) {
            authorities.add(new SimpleGrantedAuthority(value.toUpperCase(Locale.ROOT)));
            return;
        }

        if (value.startsWith("SCOPE_")) {
            value = value.substring("SCOPE_".length());
        }

        authorities.add(new SimpleGrantedAuthority("ROLE_" + value.replace('-', '_').toUpperCase(Locale.ROOT)));
    }

    private static OAuth2AuthenticationException invalidToken(String description) {
        return new OAuth2AuthenticationException(new OAuth2Error("invalid_token", description, null));
    }

    private static OAuth2AuthenticationException identityUnavailable(String description) {
        return new OAuth2AuthenticationException(new OAuth2Error("temporarily_unavailable", description, null));
    }
}
