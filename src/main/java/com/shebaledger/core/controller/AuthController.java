package com.shebaledger.core.controller;

import com.shebaledger.core.security.IdentityServerClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.HttpStatusCodeException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping({"/auth", "/v1/auth"})
public class AuthController {
    private final IdentityServerClient identityServerClient;

    public AuthController(IdentityServerClient identityServerClient) {
        this.identityServerClient = identityServerClient;
    }

    @PostMapping("/token")
    public ResponseEntity<Map<String, Object>> token() {
        try {
            Map<String, Object> body = identityServerClient.getClientCredentialsTokenResponse();
            return ResponseEntity.ok(body);
        } catch (HttpStatusCodeException ex) {
            Map<String, Object> errorBody = new LinkedHashMap<>();
            errorBody.put("error", "identity_server_error");
            errorBody.put("message", "Identity Server returned an authentication error");
            errorBody.put("details", ex.getResponseBodyAsString());
            return ResponseEntity.status(ex.getStatusCode()).body(errorBody);
        } catch (ResourceAccessException ex) {
            Map<String, Object> errorBody = new LinkedHashMap<>();
            errorBody.put("error", "identity_server_unavailable");
            errorBody.put("message", "Authorization must be issued by the Identity Server");
            errorBody.put("details", ex.getMessage() != null ? ex.getMessage() : "Identity Server call failed");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(errorBody);
        } catch (RuntimeException ex) {
            Map<String, Object> errorBody = new LinkedHashMap<>();
            errorBody.put("error", "identity_server_unavailable");
            errorBody.put("message", "Authorization must be issued by the Identity Server");
            errorBody.put("details", ex.getMessage() != null ? ex.getMessage() : "Identity Server call failed");
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(errorBody);
        }
    }
}
