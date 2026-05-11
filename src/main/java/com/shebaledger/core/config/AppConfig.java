package com.shebaledger.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.i18n.exception.LocalizedBusinessException;
import com.shebaledger.core.i18n.service.LocalizedMessageService;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/* ── Web Configuration ──────────────────────────────────────────── */
@Configuration
class WebConfig {
    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule()); [cite: 181]
        return mapper;
    }

    @Bean
    public RestClient restClient() {
        return RestClient.builder().build(); [cite: 182]
    }
}

/* ── Global Exception Handler with i18n Support ───────────────────── */
@RestControllerAdvice
@RequiredArgsConstructor
class GlobalExceptionHandler {
    
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final LocalizedMessageService localizedMessageService;

    /**
     * Handles custom business exceptions by translating the key provided in the logic.
     */
    @ExceptionHandler(LocalizedBusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleLocalizedBusiness(LocalizedBusinessException ex) {
        String translatedMessage = localizedMessageService.get(ex.getMessageKey(), ex.getArgs());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(translatedMessage));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(ex.getMessage())); [cite: 182]
    }

    @ExceptionHandler(jakarta.persistence.EntityNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleEntityNotFound(jakarta.persistence.EntityNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(ex.getMessage())); [cite: 182]
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(ex.getMessage())); [cite: 182]
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalState(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.error(ex.getMessage())); [cite: 183]
    }

    /**
     * Translates standard validation errors (e.g., @NotBlank, @Size) for the mobile UI.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", ")); [cite: 183]
        
        String message = localizedMessageService.get("error.validation.failed", details);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(message));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraint(ConstraintViolationException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error("Constraint violation: " + ex.getMessage())); [cite: 183]
    }

    /**
     * Translates malformed JSON errors using the i18n bundle.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableBody(HttpMessageNotReadableException ex) {
        log.debug("Malformed JSON request body: {}", ex.getMessage()); [cite: 184]
        String message = localizedMessageService.get("error.json.malformed");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(message));
    }

    @ExceptionHandler(ArithmeticException.class)
    public ResponseEntity<ApiResponse<Void>> handleArithmetic(ArithmeticException ex) {
        log.warn("Arithmetic error in request handling: {}", ex.getMessage(), ex); [cite: 184]
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error("Invalid numeric operation"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        log.debug("Access denied: {}", ex.getMessage()); [cite: 184]
        String message = localizedMessageService.get("api.error.forbidden");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(message));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuth(AuthenticationException ex) {
        log.debug("Authentication failed: {}", ex.getMessage()); [cite: 185]
        String message = localizedMessageService.get("api.error.unauthorized");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error(message));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Void>> handleResponseStatus(ResponseStatusException ex) {
        String message = ex.getReason() != null ? ex.getReason() : ex.getMessage(); [cite: 185]
        return ResponseEntity.status(ex.getStatusCode()).body(ApiResponse.error(message));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Resource not found")); [cite: 185]
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoHandler(NoHandlerFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Endpoint not found")); [cite: 185]
    }

    /**
     * Technical catch-all: Returns a user-friendly translated generic message 
     * while logging the English stack trace for developers.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex, WebRequest request) {
        log.error("Unhandled technical exception at {}: {}", request.getDescription(false), ex.getMessage(), ex); [cite: 186]
        String message = localizedMessageService.get("api.error.generic");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.error(message));
    }
}
