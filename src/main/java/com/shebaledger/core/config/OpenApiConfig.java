package com.shebaledger.core.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

import java.util.List;

/**
 * OpenAPI 1.0 documentation configuration.
 *
 * <p>Swagger UI is available at {@code /api/v1/swagger-ui.html} after startup.
 * Use the OAuth2 client-credentials flow against the Core Server proxy to obtain
 * a JWT and test protected endpoints with the configured superuser client.</p>
 *
 * <h3>Quick token for testing (client credentials)</h3>
 * <pre>
 *   curl -X POST http://localhost:8080/api/v1/auth/token
 * </pre>
 */
@Configuration
public class OpenApiConfig {

    @Value("${identity-server.base-url:http://localhost:9000}")
    private String identityBaseUrl;

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sheba Ledger — Core Server API")
                        .version("1.0.0")
                        .description("""
                                Core API server for the Sheba Ledger Microfinance platform.

                                **Authentication**: All protected endpoints require an OAuth 2.1 access token
                                (JWT) issued by the Identity Server (`http://localhost:9000`). In Swagger UI,
                                click **Authorize** and use the Core Server same-origin token proxy.

                                **Client credentials**: `superuser` / `vsla_slm`

                                **Base path**: `/api/v1/...`

                                ---
                                ### Key Modules
                                | Module | Base Path |
                                |---|---|
                                | Reports & Compliance | `/v1/reports` |
                                | Synchronisation | `/v1/sync` |
                                | Backup & Restore | `/v1/backup` |
                                | Communication Hub | `/v1/communication` |
                                | Location Management | `/v1/locations` |
                                | Fraud Monitoring | `/v1/fraud` |
                                | Security & Audit | `/v1/security` |
                                """)
                        .contact(new Contact()
                                .name("Sheba Ledger Team")
                                .email("admin@shebaledger.et"))
                        .license(new License()
                                .name("Addis Ababa University — Academic Project")
                                .url("https://www.aau.edu.et")))
                .servers(List.of(
                        new Server().url("http://localhost:8080/api").description("Local dev"),
                        new Server().url("https://core.shebaledger.et/api").description("Production")
                ))
                .addSecurityItem(new SecurityRequirement().addList("oauth2", List.of()))
                .components(new Components()
                        .addSecuritySchemes("oauth2",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.OAUTH2)
                                        .flows(new OAuthFlows()
                                                .clientCredentials(new OAuthFlow()
                                                        .tokenUrl("/api/v1/auth/token")))
                                        .description("OAuth 2.1 client-credentials flow proxied by the Core Server and issued by the Identity Server using the configured superuser client credentials.") )
                );
    }
}
