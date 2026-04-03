package com.shebaledger.core.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.Duration;

@Service
public class TokenCacheService {
    private static final String M2M_TOKEN_KEY = "core:m2m:token";
    private static final int BUFFER_SECONDS = 30;
    private final StringRedisTemplate redis;
    private volatile String localToken;
    private volatile Instant localTokenExpiresAt;

    private boolean isLocalTokenValid() {
        return localToken != null && localTokenExpiresAt != null && Instant.now().isBefore(localTokenExpiresAt);
    }

    public String getM2MToken() {
        if (isLocalTokenValid()) {
            return localToken;
        }

        try {
            String token = redis.opsForValue().get(M2M_TOKEN_KEY);
            if (token != null && !token.isBlank()) {
                localToken = token;
                localTokenExpiresAt = Instant.now().plus(Duration.ofMinutes(5));
            }
            return token;
        } catch (RuntimeException ex) {
            return isLocalTokenValid() ? localToken : null;
        }
    }

    public void storeM2MToken(String token, int expiresInSeconds) {
        localToken = token;
        long ttl = Math.max(expiresInSeconds - BUFFER_SECONDS, 10);
        localTokenExpiresAt = Instant.now().plusSeconds(ttl);

        try {
            redis.opsForValue().set(M2M_TOKEN_KEY, token, Duration.ofSeconds(ttl));
        } catch (RuntimeException ex) {
            // Redis is optional for local runs; token retrieval still works without caching.
        }
    }

    public void invalidateM2MToken() {
        localToken = null;
        localTokenExpiresAt = null;

        try {
            redis.delete(M2M_TOKEN_KEY);
        } catch (RuntimeException ex) {
            // ignore
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public TokenCacheService(final StringRedisTemplate redis) {
        this.redis = redis;
    }
}
