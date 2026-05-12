package com.shebaledger.core.config;
import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.security.*;
import org.springframework.context.annotation.*;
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
                .addSecurityItem(new SecurityRequirement().addList("oauth2"))
                .components(new Components().addSecuritySchemes("oauth2",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.OAUTH2)
                                .flows(new OAuthFlows().clientCredentials(new OAuthFlow().tokenUrl("/api/v1/auth/token")))
                                .description("Automatic token fetch via Core proxy -> Identity Server token endpoint")
                ));
    }
}
