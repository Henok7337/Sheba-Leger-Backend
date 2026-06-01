package com.shebaledger.core.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * HTTP client used to communicate with the Identity Server on behalf of the
 * Core Server (machine-to-machine / client_credentials flow).
 *
 * <p>When APIs that belong on the Core Server need Identity-Server data
 * (e.g. user list, group election results, or role assignments) they call
 * this client.  The superuser token is obtained once and cached in Redis
 * (see {@link TokenCacheService}).</p>
 */
@Component
public class IdentityServerClient {
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(IdentityServerClient.class);
    @Value("${identity-server.base-url}")
    private String identityBaseUrl;
    @Value("${identity-server.token-url}")
    private String identityTokenUrl;
    @Value("${spring.security.oauth2.client.registration.core-client.client-id}")
    private String clientId;
    @Value("${spring.security.oauth2.client.registration.core-client.client-secret}")
    private String clientSecret;
    @Value("${identity-server.introspection-url}")
    private String introspectionUrl;
    @Value("${identity-server.credit-score-path-template:/v1/members/%s/credit-score}")
    private String creditScorePathTemplate;
    private final RestClient restClient;
    private final TokenCacheService tokenCache;

    public String getClientCredentialsToken() {
        // Serve from cache when possible — avoids a round-trip on every M2M call.
        String cached = tokenCache.getM2MToken();
        if (cached != null && !cached.isBlank()) {
            return cached;
        }
        return (String) getClientCredentialsTokenResponse().get("access_token");
    }

    public Map<String, Object> getClientCredentialsTokenResponse() {
        String cached = tokenCache.getM2MToken();
        if (cached != null && !cached.isBlank()) {
            log.debug("Returning cached client_credentials token without calling Identity Server");
            Map<String, Object> cachedResponse = new java.util.LinkedHashMap<>();
            cachedResponse.put("access_token", cached);
            cachedResponse.put("token_type", "Bearer");
            cachedResponse.put("expires_in", 300);
            return cachedResponse;
        }

        // Only try the configured token URL and the canonical /api/v1/oauth2/token path.
        // Avoid guessing wrong endpoints (/oauth/token, /connect/token, etc.) which
        // pollute logs and cause the last-error to be a misleading 404.
        java.util.LinkedHashSet<String> candidateSet = new java.util.LinkedHashSet<>();
        if (identityTokenUrl != null && !identityTokenUrl.isBlank()) {
            candidateSet.add(identityTokenUrl.trim());
        }
        String base = identityBaseUrl != null ? identityBaseUrl.trim() : "";
        if (!base.isBlank()) {
            String normalized = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
            candidateSet.add(normalized + "/api/v1/oauth2/token");
        }
        List<String> candidates = new java.util.ArrayList<>(candidateSet);

        HttpClientErrorException lastClientError = null;
        for (String url : candidates) {
            // ── Attempt 1: Basic auth (credentials in Authorization header only) ──
            try {
                log.info("Requesting token from {} via Basic auth", url);
                Map<String, Object> resp = requestTokenWithBasicAuth(url);
                log.info("Token obtained successfully from {}", url);
                return resp;
            } catch (HttpClientErrorException ex) {
                lastClientError = ex;
                log.warn("Token request to {} (Basic auth) returned HTTP {}: {}",
                        url, ex.getStatusCode(), safeResponseBody(ex));
                if (ex.getStatusCode() != HttpStatus.UNAUTHORIZED
                        && ex.getStatusCode() != HttpStatus.FORBIDDEN) {
                    continue; // non-auth error — skip form-encoded retry
                }
            } catch (Exception ex) {
                log.warn("Token request to {} (Basic auth) failed: {}", url, ex.getMessage());
                continue;
            }

            // ── Attempt 2: form-encoded credentials (fallback for servers that
            //    reject Basic auth or require credentials only in the body) ───────
            try {
                log.info("Retrying token from {} with form-encoded credentials", url);
                Map<String, Object> resp = requestTokenWithFormCredentials(url);
                log.info("Token obtained successfully from {} (form-encoded)", url);
                return resp;
            } catch (HttpClientErrorException ex) {
                lastClientError = ex;
                log.warn("Token request to {} (form-encoded) returned HTTP {}: {}",
                        url, ex.getStatusCode(), safeResponseBody(ex));
            } catch (Exception ex) {
                log.warn("Token request to {} (form-encoded) failed: {}", url, ex.getMessage());
            }
        }

        if (lastClientError != null) {
            log.error("All token endpoints failed. Last HTTP status={}. " +
                    "Verify identity-server.token-url points to the correct endpoint.",
                    lastClientError.getStatusCode());
            throw lastClientError;
        }
        throw new RuntimeException(
                "Failed to obtain a client_credentials token from Identity Server. " +
                "Check identity-server.base-url and identity-server.token-url.");
    }

    /** RFC 6749 §2.3.1 — credentials in Authorization header, NOT in the body. */
    private Map<String, Object> requestTokenWithBasicAuth(String url) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "client_credentials");

        String encoded = Base64.getEncoder().encodeToString(
                (clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));

        return executeTokenRequest(url, body, "Basic " + encoded);
    }

    /** RFC 6749 §2.3.1 alternative — credentials in the form body. */
    private Map<String, Object> requestTokenWithFormCredentials(String url) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "client_credentials");
        body.add("client_id", clientId);
        body.add("client_secret", clientSecret);

        return executeTokenRequest(url, body, null);
    }

    private Map<String, Object> executeTokenRequest(String url,
                                                     MultiValueMap<String, String> body,
                                                     String authorizationHeader) {
        RestClient.RequestBodySpec spec = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body);

        if (authorizationHeader != null) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, authorizationHeader);
        }

        try {
            ResponseEntity<Map<String, Object>> response = spec.retrieve().toEntity(mapType());
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                String token = (String) response.getBody().get("access_token");
                Integer expiresIn = response.getBody().get("expires_in") instanceof Number n
                        ? n.intValue() : null;
                if (token != null && !token.isBlank()) {
                    tokenCache.storeM2MToken(token, expiresIn != null ? expiresIn : 300);
                }
                return response.getBody();
            }
            throw new RuntimeException("Token endpoint " + url + " returned " + response.getStatusCode());
        } catch (HttpClientErrorException ex) {
            throw ex;
        } catch (Exception ex) {
            throw ex instanceof RuntimeException ? (RuntimeException) ex : new RuntimeException(ex);
        }
    }

    public <T> ResponseEntity<T> get(String path, Class<T> responseType) {
        return restClient.get()
                .uri(identityBaseUrl + path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + getClientCredentialsToken())
                .retrieve()
                .toEntity(responseType);
    }

    public <T> ResponseEntity<T> post(String path, Object requestBody, Class<T> responseType) {
        return restClient.post()
                .uri(identityBaseUrl + path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + getClientCredentialsToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .toEntity(responseType);
    }

    public ResponseEntity<Object[]> getAllUsers() {
        return get("/v1/admin/users", Object[].class);
    }

    /**
     * Returns groups managed by the Identity Server.
     */
    public ResponseEntity<Object[]> getAllGroups() {
        return get("/v1/admin/groups", Object[].class);
    }

    /**
     * Returns a specific tenant's details from the Identity Server.
     */
    public Optional<Map<String, Object>> getTenantById(UUID tenantId) {
        if (tenantId == null) return Optional.empty();
        try {
            ResponseEntity<Map<String, Object>> response = get("/api/v1/tenants/" + tenantId, mapType());
            return Optional.ofNullable(response.getBody());
        } catch (Exception ex) {
            log.debug("Failed to fetch tenant {} from identity server: {}", tenantId, ex.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Returns a specific user's details from the Identity Server.
     * Unwraps the ApiResponse{@code <data>} wrapper when present.
     */
    @SuppressWarnings("unchecked")
    public Optional<Map<String, Object>> getUserById(String userId) {
        if (userId == null || userId.isBlank()) return Optional.empty();
        try {
            ResponseEntity<Map<String, Object>> response = get("/v1/admin/users/" + userId, mapType());
            Map<String, Object> body = response.getBody();
            if (body == null) return Optional.empty();
            // Unwrap ApiResponse wrapper if present
            if (body.get("data") instanceof Map<?, ?> data) {
                return Optional.of((Map<String, Object>) data);
            }
            // Direct object (not wrapped)
            if (body.containsKey("id")) {
                return Optional.of(body);
            }
            return Optional.empty();
        } catch (Exception ex) {
            log.debug("Failed to fetch user {} from identity server: {}", userId, ex.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Returns a specific group's details from the Identity Server.
     */
    public Optional<Map<String, Object>> getGroupById(UUID groupId) {
        if (groupId == null) return Optional.empty();
        try {
            ResponseEntity<Map<String, Object>> response = get("/v1/admin/groups/" + groupId, mapType());
            return Optional.ofNullable(response.getBody());
        } catch (Exception ex) {
            log.debug("Failed to fetch group {} from identity server: {}", groupId, ex.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Revokes all active sessions for a given user.
     */
    public ResponseEntity<Void> revokeUserSessions(String userId) {
        return post("/v1/admin/users/" + userId + "/revoke-sessions", null, Void.class);
    }

    /**
     * Introspects a token — used to validate tokens from other clients.
     */
    public ResponseEntity<Map<String, Object>> introspectToken(String token) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("token", token);

        return restClient.post()
                .uri(introspectionUrl)
                .headers(headers -> headers.setBasicAuth(clientId, clientSecret))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .toEntity(mapType());
    }

    /**
     * Fetches all users for a given tenant from the Identity Server.
     * Returns the unwrapped {@code data} list from the ApiResponse wrapper,
     * each entry being a map of user fields (id, fullName, roles, totalSavings, …).
     * Returns an empty list on any error so callers can fall back gracefully.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> fetchUsersByTenant(UUID tenantId) {
        if (tenantId == null) return List.of();
        try {
            ResponseEntity<Map<String, Object>> response = restClient.get()
                    .uri(identityBaseUrl + "/api/v1/users")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + getClientCredentialsToken())
                    .header("X-Tenant-ID", tenantId.toString())
                    .retrieve()
                    .toEntity(mapType());
            Map<String, Object> body = response.getBody();
            if (body == null) return List.of();
            Object data = body.get("data");
            if (data instanceof List<?> list) {
                return list.stream()
                        .filter(item -> item instanceof Map)
                        .map(item -> (Map<String, Object>) item)
                        .toList();
            }
            return List.of();
        } catch (Exception ex) {
            log.warn("Failed to fetch users for tenant {} from Identity Server: {}", tenantId, ex.getMessage());
            return List.of();
        }
    }

    public Optional<Integer> fetchMemberCreditScore(String identityUserId) {
        if (identityUserId == null || identityUserId.isBlank()) {
            return Optional.empty();
        }

        String encodedId = UriUtils.encodePathSegment(identityUserId, StandardCharsets.UTF_8);
        String path = String.format(creditScorePathTemplate, encodedId);
        try {
            ResponseEntity<Map<String, Object>> response = get(path, mapType());
            Map<String, Object> body = response.getBody();
            if (body == null || body.isEmpty()) {
                return Optional.empty();
            }

            Object score = body.get("creditScore");
            if (score == null) {
                score = body.get("score");
            }
            if (score instanceof Number n) {
                return Optional.of(n.intValue());
            }
            if (score instanceof String s && !s.isBlank()) {
                try {
                    return Optional.of(Integer.parseInt(s));
                } catch (NumberFormatException ignored) {
                    return Optional.empty();
                }
            }
            return Optional.empty();
        } catch (Exception ex) {
            log.debug("Credit score fetch failed for identity {}: {}", identityUserId, ex.getMessage());
            return Optional.empty();
        }
    }

    /**
     * BATCH OPTIMIZATION: Fetch credit scores for multiple members in a single HTTP request.
     * 
     * Expected endpoint: GET /v1/members/credit-scores?ids=userId1,userId2,...
     * Returns: {"userId1": 750, "userId2": 820, ...}
     * 
     * This avoids 50 sequential HTTP calls when processing a meeting with 50 members.
     */
    /**
     * Fetches all identity-server audit logs within a time window for merging into the
     * unified Core Server audit report.  Returns the raw log maps so ReportService can
     * apply its own filtering and mapping.  Returns an empty list on any error.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> fetchIdentityAuditLogs(Instant from, Instant to) {
        if (from == null || to == null) return List.of();
        try {
            String path = "/api/v1/audit/system?from=" + from.toString() + "&to=" + to.toString() + "&page=0&size=500";
            ResponseEntity<Map<String, Object>> response = get(path, mapType());
            Map<String, Object> body = response.getBody();
            if (body == null) return List.of();
            Object dataObj = body.get("data");
            if (!(dataObj instanceof Map<?, ?> dataMap)) return List.of();
            Object contentObj = dataMap.get("content");
            if (!(contentObj instanceof List<?> content)) return List.of();
            return content.stream()
                    .filter(item -> item instanceof Map)
                    .map(item -> (Map<String, Object>) item)
                    .toList();
        } catch (Exception ex) {
            log.warn("Failed to fetch identity audit logs: {}", ex.getMessage());
            return List.of();
        }
    }

    /**
     * Fetches a single identity-server audit log entry by UUID.
     * Used to back the Core Server's /v1/reports/audit-log/{logId} detail endpoint
     * when logId has the "IDN-" prefix.
     */
    @SuppressWarnings("unchecked")
    public Optional<Map<String, Object>> fetchIdentityAuditLogById(String uuid) {
        if (uuid == null || uuid.isBlank()) return Optional.empty();
        try {
            ResponseEntity<Map<String, Object>> response = get("/api/v1/audit/entry/" + uuid, mapType());
            Map<String, Object> body = response.getBody();
            if (body == null) return Optional.empty();
            Object data = body.get("data");
            if (data instanceof Map<?, ?> dataMap) {
                return Optional.of((Map<String, Object>) dataMap);
            }
            return Optional.empty();
        } catch (Exception ex) {
            log.debug("Failed to fetch identity audit log {}: {}", uuid, ex.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Fetches all scoring records from the Identity Server's /api/v1/scoring/all endpoint.
     * Each record contains userId, currentScore, riskLevel, repaymentFactor, attendanceFactor,
     * and savingsFactor.  Handles both a plain JSON array response and a wrapped
     * {@code {"data":[...]}} response.  Returns an empty list on any error.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> fetchAllScoringData() {
        try {
            // The scoring endpoint returns a plain JSON array, so we read it as Object[].
            ResponseEntity<Object[]> response = restClient.get()
                    .uri(identityBaseUrl + "/api/v1/scoring/all")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + getClientCredentialsToken())
                    .retrieve()
                    .toEntity(Object[].class);
            Object[] body = response.getBody();
            if (body == null) return List.of();
            List<Map<String, Object>> result = new java.util.ArrayList<>();
            for (Object item : body) {
                if (item instanceof Map<?, ?> m) {
                    result.add((Map<String, Object>) m);
                }
            }
            return result;
        } catch (Exception ex) {
            // Fall back: try wrapped {"data":[...]} response shape
            try {
                ResponseEntity<Map<String, Object>> response = get("/api/v1/scoring/all", mapType());
                Map<String, Object> body = response.getBody();
                if (body == null) return List.of();
                Object data = body.get("data");
                if (data instanceof List<?> list) {
                    return list.stream()
                            .filter(item -> item instanceof Map)
                            .map(item -> (Map<String, Object>) item)
                            .toList();
                }
                return List.of();
            } catch (Exception inner) {
                log.warn("Failed to fetch scoring data from identity server: {}", inner.getMessage());
                return List.of();
            }
        }
    }

    /**
     * Fetches all users belonging to the given tenant via the path-based endpoint
     * GET /api/v1/tenants/{tenantId}/users.
     * Returns an empty list on any error so callers can fall back gracefully.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> fetchTenantUsersByPath(UUID tenantId) {
        if (tenantId == null) return List.of();
        try {
            ResponseEntity<Map<String, Object>> response = get("/api/v1/tenants/" + tenantId + "/users", mapType());
            Map<String, Object> body = response.getBody();
            if (body == null) return List.of();
            Object data = body.get("data");
            if (data instanceof List<?> list) {
                return list.stream()
                        .filter(item -> item instanceof Map)
                        .map(item -> (Map<String, Object>) item)
                        .toList();
            }
            return List.of();
        } catch (Exception ex) {
            log.warn("Failed to fetch users for tenant {} from identity server: {}", tenantId, ex.getMessage());
            return List.of();
        }
    }

    public Map<String, Integer> fetchMemberCreditScoresBatch(List<String> identityUserIds) {
        if (identityUserIds == null || identityUserIds.isEmpty()) {
            return new HashMap<>();
        }

        List<String> sanitizedIds = identityUserIds.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(id -> !id.isBlank())
                .toList();

        if (sanitizedIds.isEmpty()) {
            return new HashMap<>();
        }

        final int batchSize = 25;
        Map<String, Integer> scores = new HashMap<>();

        for (int start = 0; start < sanitizedIds.size(); start += batchSize) {
            int end = Math.min(start + batchSize, sanitizedIds.size());
            List<String> batch = sanitizedIds.subList(start, end);
            String idsList = String.join(",", batch);
            String path = "/v1/members/credit-scores?ids=" + UriUtils.encodeQueryParam(idsList, StandardCharsets.UTF_8);

            try {
                ResponseEntity<Map<String, Object>> response = get(path, mapType());
                Map<String, Object> body = response.getBody();
                if (body == null || body.isEmpty()) {
                    continue;
                }

                for (Map.Entry<String, Object> entry : body.entrySet()) {
                    try {
                        int score;
                        if (entry.getValue() instanceof Number n) {
                            score = n.intValue();
                        } else if (entry.getValue() instanceof String s) {
                            score = Integer.parseInt(s);
                        } else {
                            continue;
                        }
                        scores.put(entry.getKey(), score);
                    } catch (Exception ignored) {
                        // Skip entries that can't be converted
                    }
                }
            } catch (Exception ex) {
                log.warn("Batch credit score fetch failed for {} members (batch {}-{}): {}",
                        batch.size(), start, end, ex.getMessage());
            }
        }
        return scores;
    }

    @SuppressWarnings("unchecked")
    private static Class<Map<String, Object>> mapType() {
        return (Class<Map<String, Object>>) (Class<?>) Map.class;
    }

    private static String safeResponseBody(HttpClientErrorException ex) {
        try {
            String body = ex.getResponseBodyAsString();
            return body != null ? body : "";
        } catch (Exception e) {
            return "(unable to read response body)";
        }
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public IdentityServerClient(final RestClient restClient, final TokenCacheService tokenCache) {
        this.restClient = restClient;
        this.tokenCache = tokenCache;
    }
}
