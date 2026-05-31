package com.shebaledger.core.security;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdentityServerClientTest {

    @Test
    void shouldReturnCachedTokenWithoutCallingIdentityServerWhenTokenExists() {
        RestClient restClient = mock(RestClient.class);
        TokenCacheService tokenCache = mock(TokenCacheService.class);
        when(tokenCache.getM2MToken()).thenReturn("cached-token-123");

        IdentityServerClient client = new IdentityServerClient(restClient, tokenCache);

        var response = client.getClientCredentialsTokenResponse();

        assertEquals("cached-token-123", response.get("access_token"));
        assertEquals("Bearer", response.get("token_type"));
        verify(restClient, never()).post();
    }
}

