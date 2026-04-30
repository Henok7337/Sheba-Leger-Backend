package com.shebaledger.core.chatbot.controller;

import com.shebaledger.core.chatbot.service.ShebaChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * ChatbotController: REST endpoint for the ShebaBot AI assistant.
 * 
 * Supports:
 * - Synchronous `/ask` endpoint for traditional request-response workflows
 * - Streaming `/stream` endpoint (Server-Sent Events) for low-latency word-by-word responses
 *   (ideal for local LLMs like Qwen 2.5 where generation can be slow)
 * 
 * All endpoints require OAuth 2.1 authentication (JWT token).
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/chatbot")
@RequiredArgsConstructor
@Tag(name = "Chatbot", description = "Localized AI Assistant for VSLAs")
public class ChatbotController {

    private final ShebaChatService chatService;

    /**
     * Request DTO with validation annotations.
     * Prevents null pointer exceptions from malformed client requests.
     */
    public record ChatRequest(
        @NotBlank(message = "Message cannot be empty or blank") 
        String message
    ) {}

    /**
     * Response DTO for standard synchronous calls.
     */
    public record ChatResponse(
        String response,
        String status
    ) {}

    /**
     * Standard synchronous endpoint: Send a message and wait for the full response.
     * 
     * @param request ChatRequest containing the user message
     * @param jwt JWT token containing the member ID in the 'sub' claim
     * @param lang Accept-Language header for localization (defaults to "Amharic")
     * @return ChatResponse with the AI-generated response
     */
    @PostMapping("/ask")
    @Operation(
        summary = "Send a message to ShebaBot",
        description = "Synchronous endpoint. Supports Amharic, Oromo, Tigrinya, and English. " +
                      "Waits for full response before returning."
    )
    public ChatResponse ask(
        @Valid @RequestBody ChatRequest request,
        @AuthenticationPrincipal Jwt jwt,
        @RequestHeader(name = "Accept-Language", defaultValue = "Amharic") String lang
    ) {
        String userId = jwt.getSubject();
        log.debug("Chat request received for user: {}", userId);

        try {
            String aiResponse = chatService.chat(userId, request.message(), lang);
            return new ChatResponse(aiResponse, "success");
        } catch (Exception e) {
            log.error("Error processing chat request for user {}: ", userId, e);
            return new ChatResponse(
                "I apologize, but I encountered an error processing your request. Please try again later.",
                "error"
            );
        }
    }

    /**
     * Streaming endpoint: Send a message and receive Server-Sent Events (SSE).
     * 
     * Ideal for:
     * - Local LLMs (Qwen 2.5, Llama 3.1) where word-by-word generation is visible
     * - Mobile clients (Flutter) that want to show streaming text in real-time
     * 
     * @param request ChatRequest containing the user message
     * @param jwt JWT token containing the member ID in the 'sub' claim
     * @param lang Accept-Language header for localization (defaults to "Amharic")
     * @return Flux<String> emitting response chunks as SSE events
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(
        summary = "Stream a message from ShebaBot (Server-Sent Events)",
        description = "Asynchronous endpoint that returns text chunks via SSE for improved perceived latency. " +
                      "Ideal for local LLMs (Qwen 2.5, Ollama)."
    )
    public Flux<String> askStream(
        @Valid @RequestBody ChatRequest request,
        @AuthenticationPrincipal Jwt jwt,
        @RequestHeader(name = "Accept-Language", defaultValue = "Amharic") String lang
    ) {
        String userId = jwt.getSubject();
        log.debug("Streaming chat request received for user: {}", userId);

        try {
            return chatService.streamChat(userId, request.message(), lang);
        } catch (Exception e) {
            log.error("Error initializing streaming chat for user {}: ", userId, e);
            return Flux.just("I apologize, but I encountered an error processing your request. Please try again later.");
        }
    }

    /**
     * Health check endpoint for the chatbot service.
     * 
     * @return Simple status map
     */
    @GetMapping("/health")
    @Operation(summary = "Check chatbot service health")
    public Map<String, String> health() {
        return Map.of(
            "status", "up",
            "service", "ShebaBot AI Assistant"
        );
    }
}
