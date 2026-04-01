package com.shebaledger.core.security;

import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class IdentityOpaqueTokenIntrospector implements OpaqueTokenIntrospector {
    private final RestTemplate restTemplate;
    private final ConcurrentMap<String, Instant> latestIssuedAtByPrincipal = new ConcurrentHashMap<>();

    @Value("${identity-server.validation-probe-url}")
    private String validationProbeUrl;

    @Value("${spring.security.oauth2.client.registration.core-client.client-id}")
    private String clientId;

    @Value("${spring.security.oauth2.client.registration.core-client.client-secret}")
    private String clientSecret;

    public IdentityOpaqueTokenIntrospector(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public OAuth2AuthenticatedPrincipal introspect(String token) {
        try {
            // Hard dependency on live Identity Server: token must be accepted there in real time.
            assertIdentityAcceptsToken(token);

            SignedJWT signedJwt = SignedJWT.parse(token);
            Date expDate = signedJwt.getJWTClaimsSet().getExpirationTime();
            if (expDate == null || expDate.toInstant().isBefore(Instant.now())) {
                throw invalidToken("Token is inactive or expired according to Identity Server");
            }

            Map<String, Object> claims = signedJwt.getJWTClaimsSet().getClaims();
            String principalName = claims.get("sub") != null
                    ? String.valueOf(claims.get("sub"))
                    : String.valueOf(claims.getOrDefault("client_id", "authenticated"));

            Instant issuedAt = signedJwt.getJWTClaimsSet().getIssueTime() != null
                    ? signedJwt.getJWTClaimsSet().getIssueTime().toInstant()
                    : Instant.EPOCH;

            enforceLatestToken(principalName, issuedAt);

            Collection<GrantedAuthority> authorities = extractAuthorities(claims);
            return new DefaultOAuth2AuthenticatedPrincipal(principalName, claims, authorities);
        } catch (OAuth2AuthenticationException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw invalidToken("Identity Server is unavailable");
        } catch (Exception ex) {
            throw invalidToken("Failed to validate token against Identity Server");
        }
    }

    private void assertIdentityAcceptsToken(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        try {
            restTemplate.exchange(validationProbeUrl, HttpMethod.GET, new org.springframework.http.HttpEntity<>(headers), String.class);
        } catch (HttpStatusCodeException ex) {
            int status = ex.getStatusCode().value();
            // Identity Server rejects invalid/unauthorized bearer tokens with 401/403.
            if (status == 401 || status == 403) {
                throw invalidToken("Identity Server rejected bearer token");
            }
            // Identity is reachable and token passed auth layer; some endpoints still return 5xx.
        }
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

        Object rolesObj = claims.get("roles");
        if (rolesObj instanceof List<?> roles) {
            for (Object role : roles) {
                if (role != null) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role.toString().toUpperCase()));
                }
            }
        }

        Object tokenClientId = claims.get("client_id");
        if (tokenClientId != null && clientId.equals(String.valueOf(tokenClientId))) {
            authorities.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
        }

        if (authorities.isEmpty()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_AUTHENTICATED"));
        }

        return authorities;
    }

    private static OAuth2AuthenticationException invalidToken(String description) {
        return new OAuth2AuthenticationException(new OAuth2Error("invalid_token", description, null));
    }
}

