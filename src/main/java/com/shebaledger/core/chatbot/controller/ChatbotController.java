package com.shebaledger.core.chatbot.controller;

import com.shebaledger.core.chatbot.service.KnowledgeIngestionService;
import com.shebaledger.core.chatbot.service.ShebaChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;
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
@RequestMapping("/v1/chatbot")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "spring.ai", name = "enabled", havingValue = "true", matchIfMissing = false)
@Tag(name = "Chatbot", description = "Localized AI Assistant for VSLAs")
public class ChatbotController {

    private final ShebaChatService chatService;
    private final ChatMemory chatMemory;
    private final ObjectProvider<KnowledgeIngestionService> ingestionServiceProvider;

    /**
     * Request DTO with validation annotations.
     * Prevents null pointer exceptions from malformed client requests.
     */
    public record ChatRequest(
        @NotBlank(message = "Message cannot be empty or blank")
        String message,
        String sessionId
    ) {}

    /**
     * Response DTO for standard synchronous calls.
     */
    public record ChatResponse(
        String response,
        String status
    ) {}

    @PostMapping("/ask")
    @Operation(summary = "Ask a question to ShebaBot", description = "Synchronous chat endpoint for standard request/response usage.")
    public ResponseEntity<ChatResponse> ask(
        @Valid @RequestBody ChatRequest request,
        @AuthenticationPrincipal Jwt jwt
    ) {
        String conversationId = buildConversationId(jwt.getSubject(), request.sessionId());
        log.debug("Synchronous chat request received for conversation: {}", conversationId);
        String response = chatService.chat(conversationId, jwt, request.message());
        return ResponseEntity.ok(new ChatResponse(response, "success"));
    }

    /**
     * Streaming endpoint: Send a message and receive Server-Sent Events.
     * 
     * @param message The user message
     * @param sessionId Optional session ID
     * @param jwt JWT token containing the member ID
     * @return Flux of ServerSentEvent with response chunks
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(
        summary = "Stream a message from ShebaBot (Server-Sent Events)",
        description = "Streaming endpoint for mobile clients. Emits text chunks as SSE events while the model generates the response."
    )
    public Flux<ServerSentEvent<String>> stream(
        @RequestParam String message,
        @RequestParam(required = false) String sessionId,
        @AuthenticationPrincipal Jwt jwt
    ) {
        String conversationId = buildConversationId(jwt.getSubject(), sessionId);
        log.debug("Streaming chat request received for conversation: {}", conversationId);

        return chatService.streamResponse(conversationId, jwt, message)
                .map(chunk -> ServerSentEvent.builder(chunk).build())
                .onErrorResume(e -> {
                    log.error("Error streaming chat response for conversation {}: {}", conversationId, e.getMessage(), e);
                    return Flux.just(ServerSentEvent.builder("Error generating response.").build());
                });
    }

    @GetMapping("/history")
    @Operation(summary = "Get chat history for the authenticated user")
    public ResponseEntity<List<ChatHistoryEntry>> getHistory(
        @RequestParam(required = false) String sessionId,
        @AuthenticationPrincipal Jwt jwt
    ) {
        String conversationId = buildConversationId(jwt.getSubject(), sessionId);
        List<Message> messages = chatMemory.get(conversationId, 100);
        List<ChatHistoryEntry> history = messages.stream()
            .map(message -> new ChatHistoryEntry(
                message.getMessageType().getValue(),
                message.getContent()
            ))
            .toList();
        return ResponseEntity.ok(history);
    }

    public record ChatHistoryEntry(String role, String content) {}

    @PostMapping("/admin/ingest")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('NGO_ADMIN')")
    @Operation(summary = "Admin: Trigger manual PGVector knowledge ingestion")
    public ResponseEntity<Map<String, String>> triggerIngestion() {
        try {
            KnowledgeIngestionService ingestionService = ingestionServiceProvider.getIfAvailable();
            if (ingestionService == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "status", "error",
                    "message", "Knowledge ingestion is not enabled in this deployment"
                ));
            }
            ingestionService.ingest();
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Knowledge base updated successfully"
            ));
        } catch (Exception e) {
            log.error("Manual ingestion failed", e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Ingestion failed"
            ));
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
     * @return Flux<String> emitting response chunks as SSE events
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(
        summary = "Stream a message from ShebaBot (Server-Sent Events)",
        description = "Asynchronous endpoint that returns text chunks via SSE for improved perceived latency. Ideal for local LLMs."
    )
    public Flux<ServerSentEvent<String>> askStream(
        @Valid @RequestBody ChatRequest request,
        @AuthenticationPrincipal Jwt jwt
    ) {
        String conversationId = buildConversationId(jwt.getSubject(), request.sessionId());
        log.debug("Streaming chat request received for conversation: {}", conversationId);

        return chatService.streamChat(conversationId, jwt, request.message())
                .map(chunk -> ServerSentEvent.builder(chunk).build())
                .onErrorResume(e -> {
                    log.error("Error streaming chat response for conversation {}: {}", conversationId, e.getMessage(), e);
                    return Flux.just(ServerSentEvent.builder("Error generating response.").build());
                });
    }

    private String buildConversationId(String userId, String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return userId + "_default";
        }
        return userId + "_" + sessionId.trim();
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
