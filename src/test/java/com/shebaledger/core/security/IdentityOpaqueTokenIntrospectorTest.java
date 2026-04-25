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
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate);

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
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate);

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
    void shouldFailWhenActiveClaimIsMissing() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate);

        when(restTemplate.exchange(anyString(), any(), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(Map.of(
                        "sub", "member-missing-active"
                )));

        assertThrows(OAuth2AuthenticationException.class, () -> introspector.introspect("opaque-token-missing-active"));
    }

    @Test
    void shouldReturnTemporarilyUnavailableWhenIdentityIsDownForOpaqueToken() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate);

        when(restTemplate.exchange(anyString(), any(), any(), any(ParameterizedTypeReference.class)))
                .thenThrow(new RestClientException("identity down"));

        OAuth2AuthenticationException ex = assertThrows(
                OAuth2AuthenticationException.class,
                () -> introspector.introspect("opaque-token")
        );

        assertEquals("temporarily_unavailable", ex.getError().getErrorCode());
    }


    @Test
    void shouldFailWhenIdentityIsDownForJwtToken() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate);

        when(restTemplate.exchange(anyString(), any(), any(), any(ParameterizedTypeReference.class)))
                .thenThrow(new RestClientException("identity down"));

        OAuth2AuthenticationException ex = assertThrows(
                OAuth2AuthenticationException.class,
                () -> introspector.introspect("header.payload.signature")
        );

        assertEquals("temporarily_unavailable", ex.getError().getErrorCode());
    }


    private IdentityOpaqueTokenIntrospector introspector(RestTemplate restTemplate) {
        IdentityOpaqueTokenIntrospector introspector = new IdentityOpaqueTokenIntrospector(restTemplate);
        ReflectionTestUtils.setField(introspector, "identityBaseUrl", "http://localhost:9000");
        ReflectionTestUtils.setField(introspector, "introspectionUrl", "http://localhost:9000/api/v1/oauth2/introspect");
        ReflectionTestUtils.setField(introspector, "validationProbeUrl", "http://localhost:9000/api/v1/oauth2/validate");
        ReflectionTestUtils.setField(introspector, "identitySwaggerUrl", "http://localhost:9000/api/v1/swagger-ui/index.html");
        ReflectionTestUtils.setField(introspector, "enforceLatestToken", false);
        ReflectionTestUtils.setField(introspector, "clientId", "superuser");
        ReflectionTestUtils.setField(introspector, "clientSecret", "secret");
        return introspector;
    }
}

