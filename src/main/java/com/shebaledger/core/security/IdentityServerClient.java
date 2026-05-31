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
        return (String) getClientCredentialsTokenResponse().get("access_token");
    }

    public Map<String, Object> getClientCredentialsTokenResponse() {
        List<String> candidates = new java.util.ArrayList<>();
        String base = identityBaseUrl != null ? identityBaseUrl.trim() : "";
        if (!base.isBlank()) {
            String normalized = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
            candidates.add(normalized + "/api/v1/oauth2/token");
            candidates.add(normalized + "/oauth2/token");
            candidates.add(normalized + "/v1/oauth2/token");
            candidates.add(normalized + "/connect/token");
            candidates.add(normalized + "/oauth/token");
        }

        if (identityTokenUrl != null && !identityTokenUrl.isBlank()) {
            String trimmed = identityTokenUrl.trim();
            if (!candidates.contains(trimmed)) candidates.add(trimmed);
        }

        HttpClientErrorException lastClientError = null;
        for (String url : candidates) {
            try {
                log.info("Attempting token request to {} (Basic auth)", url);
                Map<String, Object> resp = requestClientCredentialsToken(url, true);
                log.info("Token request successful to {}", url);
                return resp;
            } catch (HttpClientErrorException ex) {
                lastClientError = ex;
                log.warn("Token request to {} returned HTTP {}: {}", url, ex.getStatusCode(), safeResponseBody(ex));
                if (ex.getStatusCode() == HttpStatus.UNAUTHORIZED || ex.getStatusCode() == HttpStatus.FORBIDDEN) {
                    try {
                        log.info("Retrying token request to {} (form-encoded credentials)", url);
                        Map<String, Object> resp = requestClientCredentialsToken(url, false);
                        log.info("Token request (form) successful to {}", url);
                        return resp;
                    } catch (HttpClientErrorException ex2) {
                        lastClientError = ex2;
                        log.warn("Token request (form) to {} returned HTTP {}: {}", url, ex2.getStatusCode(), safeResponseBody(ex2));
                    }
                }
            } catch (Exception ex) {
                log.debug("Token request to {} failed: {}", url, ex.getMessage());
            }
        }

        if (lastClientError != null) {
            log.error("Identity Server token requests all failed. Last HTTP status={}", lastClientError.getStatusCode());
            throw lastClientError;
        }

        throw new RuntimeException("Failed to obtain client_credentials token from Identity Server (no candidate endpoints succeeded). Check identity-server.base-url and identity-server.token-url configuration.");
    }

    private Map<String, Object> requestClientCredentialsToken(boolean basicAuth) {
        return requestClientCredentialsToken(identityTokenUrl, basicAuth);
    }

    private Map<String, Object> requestClientCredentialsToken(String url, boolean basicAuth) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "client_credentials");
        body.add("client_id", clientId);
        body.add("client_secret", clientSecret);

        RestClient.RequestBodySpec spec = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body);

        if (basicAuth) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, "Basic " + Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes()));
        }

        try {
            ResponseEntity<Map<String, Object>> response = spec.retrieve().toEntity(mapType());
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                String token = (String) response.getBody().get("access_token");
                Integer expiresIn = response.getBody().get("expires_in") instanceof Number n ? n.intValue() : null;
                if (token != null && !token.isBlank()) {
                    tokenCache.storeM2MToken(token, expiresIn != null ? expiresIn : 300);
                }
                return response.getBody();
            }
            log.warn("Token endpoint {} returned non-2xx status {}", url, response.getStatusCode());
            throw new RuntimeException("Failed to obtain client_credentials token from Identity Server at " + url + " status=" + response.getStatusCode());
        } catch (HttpClientErrorException ex) {
            log.warn("HTTP error from token endpoint {}: {} - {}", url, ex.getStatusCode(), safeResponseBody(ex));
            throw ex;
        } catch (Exception ex) {
            log.warn("Non-HTTP error when calling token endpoint {}: {}", url, ex.getMessage());
            throw new RuntimeException(ex);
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

    private static Map<String, Object> cachedTokenResponse(String token) {
        Map<String, Object> cachedResponse = new java.util.LinkedHashMap<>();
        cachedResponse.put("access_token", token);
        cachedResponse.put("token_type", "Bearer");
        cachedResponse.put("expires_in", 300);
        return cachedResponse;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public IdentityServerClient(final RestClient restClient, final TokenCacheService tokenCache) {
        this.restClient = restClient;
        this.tokenCache = tokenCache;
    }
}
