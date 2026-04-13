package com.shebaledger.core.config;
import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import java.util.List;
@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sheba Ledger Core Server API")
                        .version("1.0.0")
                        .description("Core API server. Swagger auto-fetches tokens through Core, and Core fetches the real token from Identity Server.")
                )
                .servers(List.of(new Server().url("http://localhost:8080/api").description("Local dev")))
                .addSecurityItem(new SecurityRequirement().addList("oauth2"))
                .components(new Components().addSecuritySchemes("oauth2",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.OAUTH2)
                                .flows(new OAuthFlows().clientCredentials(new OAuthFlow().tokenUrl("/api/v1/auth/token")))
                                .description("Automatic token fetch via Core proxy -> Identity Server token endpoint")
                ));
    }
}
