package com.shebaledger.core.security;

import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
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
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class IdentityOpaqueTokenIntrospector implements OpaqueTokenIntrospector {
    private final RestTemplate restTemplate;
    private final JwtDecoder jwtDecoder;
    private final ConcurrentMap<String, Instant> latestIssuedAtByPrincipal = new ConcurrentHashMap<>();

    @Value("${identity-server.base-url:http://localhost:9000}")
    private String identityBaseUrl;

    @Value("${identity-server.introspection-url}")
    private String introspectionUrl;

    @Value("${spring.security.oauth2.client.registration.core-client.client-id}")
    private String clientId;

    @Value("${spring.security.oauth2.client.registration.core-client.client-secret}")
    private String clientSecret;

    public IdentityOpaqueTokenIntrospector(RestTemplate restTemplate, ObjectProvider<JwtDecoder> jwtDecoderProvider) {
        this.restTemplate = restTemplate;
        this.jwtDecoder = jwtDecoderProvider.getIfAvailable();
    }

    @Override
    public OAuth2AuthenticatedPrincipal introspect(String token) {
        try {
            Map<String, Object> introspection = introspectTokenAtIdentityServer(token);
            if (!isActive(introspection)) {
                throw invalidToken("Token is inactive according to Identity Server");
            }

            SignedJWT signedJwt = SignedJWT.parse(token);
            Date expDate = signedJwt.getJWTClaimsSet().getExpirationTime();
            if (expDate == null || expDate.toInstant().isBefore(Instant.now())) {
                throw invalidToken("Token is inactive or expired according to Identity Server");
            }

            Map<String, Object> claims = new LinkedHashMap<>(signedJwt.getJWTClaimsSet().getClaims());
            claims.putAll(introspection);
            return buildPrincipal(claims, signedJwt.getJWTClaimsSet().getIssueTime());
        } catch (OAuth2AuthenticationException ex) {
            throw ex;
        } catch (RestClientException ex) {
            return validateLocallyWhenIdentityUnavailable(token);
        } catch (Exception ex) {
            throw invalidToken("Failed to validate token against Identity Server");
        }
    }

    private Map<String, Object> introspectTokenAtIdentityServer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setBasicAuth(clientId, clientSecret);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("token", token);

        RestClientException lastError = null;
        for (String url : candidateIntrospectionUrls()) {
            try {
                ResponseEntity<Map> response = restTemplate.exchange(
                        url,
                        HttpMethod.POST,
                        new HttpEntity<>(body, headers),
                        Map.class
                );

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

    private OAuth2AuthenticatedPrincipal validateLocallyWhenIdentityUnavailable(String token) {
        if (jwtDecoder == null) {
            throw invalidToken("Identity Server is unavailable and local JWT validation is not configured");
        }

        try {
            Jwt jwt = jwtDecoder.decode(token);
            Map<String, Object> claims = new LinkedHashMap<>(jwt.getClaims());
            Date issuedAt = jwt.getIssuedAt() != null ? Date.from(jwt.getIssuedAt()) : null;
            return buildPrincipal(claims, issuedAt);
        } catch (JwtException ex) {
            throw invalidToken("Identity Server is unavailable and token validation failed");
        }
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
            candidates.add(normalized + "/oauth2/introspect");
            candidates.add(normalized + "/v1/oauth2/introspect");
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
        return true;
    }

    private void enforceLatestToken(String principalName, Instant issuedAt) {
        latestIssuedAtByPrincipal.compute(principalName, (key, latestSeen) -> {
            if (latestSeen != null && issuedAt.isBefore(latestSeen)) {
                throw invalidToken("Token has been superseded by a newer login token");
            }
            return issuedAt.isAfter(latestSeen != null ? latestSeen : Instant.EPOCH) ? issuedAt : latestSeen;
        });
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
}
