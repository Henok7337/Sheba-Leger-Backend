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
 * Click "Authorise" and paste a JWT obtained from the Identity Server
 * ({@code POST http://localhost:9000/oauth2/token}) to test protected endpoints.</p>
 *
 * <h3>Quick token for testing (superuser)</h3>
 * <pre>
 *   curl -X POST http://localhost:9000/oauth2/token \
 *     -d "grant_type=password&username=superuser&password=vsla_slm" \
 *     -u sheba-core-server:core-server-secret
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

                                **Authentication**: All protected endpoints require a JWT issued by the
                                Identity Server (`http://localhost:9000`). Click **Authorize** and paste your
                                Bearer token.

                                **Superuser credentials**: `superuser / vsla_slm`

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
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("JWT token from Identity Server: POST " +
                                                identityBaseUrl + "/oauth2/token"))
                );
    }
}
