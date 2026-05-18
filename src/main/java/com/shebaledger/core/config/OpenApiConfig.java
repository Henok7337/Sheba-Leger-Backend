package com.shebaledger.core.config;
import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.security.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
@Configuration
public class OpenApiConfig {
    @Value("${server.servlet.context-path:}")
    private String contextPath;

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
                                .flows(new OAuthFlows().clientCredentials(new OAuthFlow().tokenUrl(resolveTokenUrl())))
                                .description("Automatic token fetch via Core proxy -> Identity Server token endpoint")
                ));
    }

    private String resolveTokenUrl() {
        String prefix = contextPath == null ? "" : contextPath.trim();
        if (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        return prefix.isEmpty() ? "/v1/auth/token" : prefix + "/v1/auth/token";
    }
}
