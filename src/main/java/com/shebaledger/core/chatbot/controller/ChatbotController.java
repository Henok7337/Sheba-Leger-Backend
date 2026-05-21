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
@Slf4j
@RestController
@RequestMapping("/v1/chatbot")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "spring.ai", name = "enabled", havingValue = "true", matchIfMissing = false)

public class ChatbotController {

    private final ShebaChatService chatService;
    private final ChatMemory chatMemory;
    private final ObjectProvider<KnowledgeIngestionService> ingestionServiceProvider;

    public record ChatRequest(
        @NotBlank(message = "Message cannot be empty or blank")
        String message,
        String sessionId
    ) {}

    public record ChatResponse(
        String response,
        String status
    ) {}

    @PostMapping("/ask")
    public ResponseEntity<ChatResponse> ask(
        @Valid @RequestBody ChatRequest request,
        @AuthenticationPrincipal Jwt jwt
    ) {
        String conversationId = buildConversationId(jwt.getSubject(), request.sessionId());
        log.debug("Synchronous chat request received for conversation: {}", conversationId);
        String response = chatService.chat(conversationId, jwt, request.message());
        return ResponseEntity.ok(new ChatResponse(response, "success"));
    }


    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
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

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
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
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
            "status", "up",
            "service", "ShebaBot AI Assistant"
        );
    }
}
