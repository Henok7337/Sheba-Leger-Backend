package com.shebaledger.core.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.jspecify.annotations.NonNull;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Converts a JWT (issued by the Identity Server) into a Spring Security
 * authentication token.
 *
 * <p>The Identity Server embeds roles in two possible claim locations:
 * <ul>
 *   <li>{@code roles} — flat list of strings</li>
 *   <li>{@code realm_access.roles} — Keycloak-style nested map</li>
 *   <li>{@code resource_access.<clientId>.roles} — client-scoped roles</li>
 * </ul>
 * The superuser ({@code superuser / vsla_slm}) carries the role
 * {@code SUPER_ADMIN} which grants access to all endpoints.
 */
@Component
public class CoreJwtAuthenticationConverter
        implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final String ROLES_CLAIM      = "roles";
    private static final String REALM_ACCESS     = "realm_access";
    private static final String RESOURCE_ACCESS  = "resource_access";
    private static final String CLIENT_ID_CLAIM  = "client_id";

    @Value("${spring.security.oauth2.client.registration.core-client.client-id:superuser}")
    private String clientId;

    @Override
    public AbstractAuthenticationToken convert(@NonNull Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }

    @SuppressWarnings("unchecked")
    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        // 1. flat "roles" claim ─────────────────────────────────────────────
        List<String> flatRoles = jwt.getClaimAsStringList(ROLES_CLAIM);
        if (flatRoles != null && !flatRoles.isEmpty()) {
            return toAuthorities(flatRoles);
        }

        // 2. realm_access.roles ─────────────────────────────────────────────
        Map<String, Object> realmAccess =
                jwt.getClaimAsMap(REALM_ACCESS);
        if (realmAccess != null) {
            Object roles = realmAccess.get(ROLES_CLAIM);
            if (roles instanceof List) {
                return toAuthorities((List<String>) roles);
            }
        }

        // 3. resource_access.<clientId>.roles ───────────────────────────────
        Map<String, Object> resourceAccess =
                jwt.getClaimAsMap(RESOURCE_ACCESS);
        if (resourceAccess != null) {
            Object clientEntry = resourceAccess.get(clientId);
            if (clientEntry instanceof Map) {
                Object roles = ((Map<?, ?>) clientEntry).get(ROLES_CLAIM);
                if (roles instanceof List) {
                    return toAuthorities((List<String>) roles);
                }
            }
        }

        // Client-credentials token fallback: if the token was issued for the
        // configured core client, treat it as SUPER_ADMIN in the Core API.
        String tokenClientId = jwt.getClaimAsString(CLIENT_ID_CLAIM);
        if (clientId.equals(tokenClientId)) {
            return toAuthorities(List.of("SUPER_ADMIN"));
        }

        return Collections.emptyList();
    }

    private Collection<GrantedAuthority> toAuthorities(List<String> roles) {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                .collect(Collectors.toSet());
    }
}
