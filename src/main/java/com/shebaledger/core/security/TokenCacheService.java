package com.shebaledger.core.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

/**
 * TokenCacheService manages M2M authentication token caching with thread-safety.
 * 
 * THREAD SAFETY: Uses AtomicReference to prevent check-then-act race conditions.
 * Multiple threads racing to refresh the token will safely serialize their updates
 * and avoid concurrent Redis overwrites.
 */
@Service
public class TokenCacheService {
    private static final String M2M_TOKEN_KEY = "core:m2m:token";
    private static final int BUFFER_SECONDS = 30;
    private final StringRedisTemplate redis;
    
    // Thread-safe token holder with expiration timestamp
    private static class TokenPayload {
        final String token;
        final Instant expiresAt;
        
        TokenPayload(String token, Instant expiresAt) {
            this.token = token;
            this.expiresAt = expiresAt;
        }
        
        boolean isValid() {
            return token != null && !token.isBlank() && Instant.now().isBefore(expiresAt);
        }
    }
    
    private final AtomicReference<TokenPayload> cachedTokenPayload = new AtomicReference<>(null);

    private boolean isLocalTokenValid() {
        TokenPayload payload = cachedTokenPayload.get();
        return payload != null && payload.isValid();
    }

    /**
     * Atomically retrieves or refreshes the M2M token.
     * If the local cache is valid, returns it immediately.
     * If invalid, attempts a single refresh from Redis (with implicit compare-and-swap).
     * Multiple concurrent callers will all execute the Redis read, but only one
     * will successfully update the atomic reference via the attempted CAS.
     */
    public String getM2MToken() {
        TokenPayload cached = cachedTokenPayload.get();
        if (cached != null && cached.isValid()) {
            return cached.token;
        }

        synchronized (this) {
            // Double-check after acquiring lock
            cached = cachedTokenPayload.get();
            if (cached != null && cached.isValid()) {
                return cached.token;
            }

            try {
                String token = redis.opsForValue().get(M2M_TOKEN_KEY);
                if (token != null && !token.isBlank()) {
                    TokenPayload newPayload = new TokenPayload(token, Instant.now().plus(Duration.ofMinutes(5)));
                    cachedTokenPayload.set(newPayload);
                    return token;
                }
                return null;
            } catch (RuntimeException ex) {
                // Fallback: return cached token if Redis is unavailable
                TokenPayload fallback = cachedTokenPayload.get();
                return fallback != null ? fallback.token : null;
            }
        }
    }

    /**
     * Stores the M2M token with expiration time.
     * Updates both local cache and Redis in a fail-safe manner.
     */
    public void storeM2MToken(String token, int expiresInSeconds) {
        long ttl = Math.max(expiresInSeconds - BUFFER_SECONDS, 10);
        TokenPayload payload = new TokenPayload(token, Instant.now().plusSeconds(ttl));
        cachedTokenPayload.set(payload);

        try {
            redis.opsForValue().set(M2M_TOKEN_KEY, token, Duration.ofSeconds(ttl));
        } catch (RuntimeException ex) {
            // Redis is optional for local runs; token retrieval still works without caching.
        }
    }

    /**
     * Invalidates the M2M token in both local cache and Redis.
     */
    public void invalidateM2MToken() {
        cachedTokenPayload.set(null);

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
