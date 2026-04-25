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
import org.springframework.web.client.RestClient;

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
    @SuppressWarnings("unchecked")
    void shouldAcceptOpaqueTokenFromIdentityIntrospectionWithoutJwtParsing() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestBodyUriSpec uriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.headers(any())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.body(any(Object.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);

        JwtDecoder jwtDecoder = mock(JwtDecoder.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restClient, jwtDecoder);

        Instant now = Instant.now();
        when(responseSpec.toEntity(any(ParameterizedTypeReference.class)))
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
<<<<<<< HEAD
    @SuppressWarnings("unchecked")
    void shouldReturnTemporarilyUnavailableWhenIdentityIsDownForOpaqueToken() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestBodyUriSpec uriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
=======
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
>>>>>>> 8e0f030adf0df63c0a863fdd9bc5669805316e5b

        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.headers(any())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.body(any(Object.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);

        JwtDecoder jwtDecoder = mock(JwtDecoder.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restClient, jwtDecoder);

        when(responseSpec.toEntity(any(ParameterizedTypeReference.class)))
                .thenThrow(new RestClientException("identity down"));

        OAuth2AuthenticationException ex = assertThrows(
                OAuth2AuthenticationException.class,
                () -> introspector.introspect("opaque-token")
        );

        assertEquals("temporarily_unavailable", ex.getError().getErrorCode());
    }


    @Test
<<<<<<< HEAD
    @SuppressWarnings("unchecked")
    void shouldFallbackToLocalJwtWhenIdentityIsDownForJwtToken() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestBodyUriSpec uriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
=======
    void shouldFailWhenIdentityIsDownForJwtToken() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restTemplate);
>>>>>>> 8e0f030adf0df63c0a863fdd9bc5669805316e5b

        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.headers(any())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.body(any(Object.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);

        JwtDecoder jwtDecoder = mock(JwtDecoder.class);
        IdentityOpaqueTokenIntrospector introspector = introspector(restClient, jwtDecoder);

        when(responseSpec.toEntity(any(ParameterizedTypeReference.class)))
                .thenThrow(new RestClientException("identity down"));

<<<<<<< HEAD
        Instant now = Instant.now();
        Jwt jwt = Jwt.withTokenValue("header.payload.signature")
                .header("alg", "RS256")
                .issuedAt(now.minusSeconds(10))
                .expiresAt(now.plusSeconds(600))
                .claim("sub", "member-2")
                .build();

        when(jwtDecoder.decode("header.payload.signature")).thenReturn(jwt);
=======
        OAuth2AuthenticationException ex = assertThrows(
                OAuth2AuthenticationException.class,
                () -> introspector.introspect("header.payload.signature")
        );
>>>>>>> 8e0f030adf0df63c0a863fdd9bc5669805316e5b

        assertEquals("temporarily_unavailable", ex.getError().getErrorCode());
    }


<<<<<<< HEAD
    private IdentityOpaqueTokenIntrospector introspector(RestClient restClient, JwtDecoder jwtDecoder) {
        @SuppressWarnings("unchecked")
        ObjectProvider<JwtDecoder> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(jwtDecoder);

        IdentityOpaqueTokenIntrospector introspector = new IdentityOpaqueTokenIntrospector(restClient, provider);
=======
    private IdentityOpaqueTokenIntrospector introspector(RestTemplate restTemplate) {
        IdentityOpaqueTokenIntrospector introspector = new IdentityOpaqueTokenIntrospector(restTemplate);
>>>>>>> 8e0f030adf0df63c0a863fdd9bc5669805316e5b
        ReflectionTestUtils.setField(introspector, "identityBaseUrl", "http://localhost:9000");
        ReflectionTestUtils.setField(introspector, "introspectionUrl", "http://localhost:9000/api/v1/oauth2/introspect");
        ReflectionTestUtils.setField(introspector, "validationProbeUrl", "http://localhost:9000/api/v1/oauth2/validate");
        ReflectionTestUtils.setField(introspector, "identitySwaggerUrl", "http://localhost:9000/api/v1/swagger-ui/index.html");
<<<<<<< HEAD
        ReflectionTestUtils.setField(introspector, "allowUnverifiedJwtFallback", true);
=======
        ReflectionTestUtils.setField(introspector, "enforceLatestToken", false);
>>>>>>> 8e0f030adf0df63c0a863fdd9bc5669805316e5b
        ReflectionTestUtils.setField(introspector, "clientId", "superuser");
        ReflectionTestUtils.setField(introspector, "clientSecret", "secret");
        return introspector;
    }
}

