package com.shebaledger.core.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IdentityOpaqueTokenIntrospectorTest {

    @Test
    void shouldAcceptOpaqueTokenFromIdentityIntrospectionWithoutJwtParsing() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        JwtDecoder jwtDecoder = mock(JwtDecoder.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate, jwtDecoder);

        Instant now = Instant.now();
        when(restTemplate.exchange(anyString(), any(), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(Map.of(
                        "active", true,
                        "sub", "member-1",
                        "exp", now.plusSeconds(600).getEpochSecond(),
                        "iat", now.minusSeconds(10).getEpochSecond()
                )));

        OAuth2AuthenticatedPrincipal principal = introspector.introspect("opaque-token");

        assertNotNull(principal);
        assertEquals("member-1", principal.getName());
    }

    @Test
    void shouldAcceptActiveOpaqueTokenWithoutExpClaim() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        JwtDecoder jwtDecoder = mock(JwtDecoder.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate, jwtDecoder);

        when(restTemplate.exchange(anyString(), any(), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(Map.of(
                        "active", true,
                        "sub", "member-no-exp"
                )));

        OAuth2AuthenticatedPrincipal principal = introspector.introspect("opaque-token-no-exp");

        assertNotNull(principal);
        assertEquals("member-no-exp", principal.getName());
    }

    @Test
    void shouldReturnTemporarilyUnavailableWhenIdentityIsDownForOpaqueToken() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        JwtDecoder jwtDecoder = mock(JwtDecoder.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate, jwtDecoder);

        when(restTemplate.exchange(anyString(), any(), any(), any(ParameterizedTypeReference.class)))
                .thenThrow(new RestClientException("identity down"));

        OAuth2AuthenticationException ex = assertThrows(
                OAuth2AuthenticationException.class,
                () -> introspector.introspect("opaque-token")
        );

        assertEquals("temporarily_unavailable", ex.getError().getErrorCode());
    }


    @Test
    void shouldFallbackToLocalJwtWhenIdentityIsDownForJwtToken() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        JwtDecoder jwtDecoder = mock(JwtDecoder.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate, jwtDecoder);

        when(restTemplate.exchange(anyString(), any(), any(), any(ParameterizedTypeReference.class)))
                .thenThrow(new RestClientException("identity down"));

        Instant now = Instant.now();
        Jwt jwt = Jwt.withTokenValue("header.payload.signature")
                .header("alg", "RS256")
                .issuedAt(now.minusSeconds(10))
                .expiresAt(now.plusSeconds(600))
                .claim("sub", "member-2")
                .build();
        when(jwtDecoder.decode("header.payload.signature")).thenReturn(jwt);

        OAuth2AuthenticatedPrincipal principal = introspector.introspect("header.payload.signature");

        assertNotNull(principal);
        assertEquals("member-2", principal.getName());
    }


    private IdentityOpaqueTokenIntrospector introspector(RestTemplate restTemplate, JwtDecoder jwtDecoder) {
        @SuppressWarnings("unchecked")
        ObjectProvider<JwtDecoder> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(jwtDecoder);

        IdentityOpaqueTokenIntrospector introspector = new IdentityOpaqueTokenIntrospector(restTemplate, provider);
        ReflectionTestUtils.setField(introspector, "identityBaseUrl", "http://localhost:9000");
        ReflectionTestUtils.setField(introspector, "introspectionUrl", "http://localhost:9000/api/v1/oauth2/introspect");
        ReflectionTestUtils.setField(introspector, "validationProbeUrl", "http://localhost:9000/api/v1/oauth2/validate");
        ReflectionTestUtils.setField(introspector, "identitySwaggerUrl", "http://localhost:9000/api/v1/swagger-ui/index.html");
        ReflectionTestUtils.setField(introspector, "allowUnverifiedJwtFallback", true);
        ReflectionTestUtils.setField(introspector, "enforceLatestToken", false);
        ReflectionTestUtils.setField(introspector, "clientId", "superuser");
        ReflectionTestUtils.setField(introspector, "clientSecret", "secret");
        return introspector;
    }
}

