package com.shebaledger.core.chatbot.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShebaChatService {

    private final ChatClient shebaChatClient;

    /**
     * Standard blocking request. Waits for the full response from Ollama.
     * DELTA: Injecting memberId into advisor context for per-user session isolation.
     * RAG and function calling are pre-configured in ChatbotConfig.java bean.
     */
    public String chat(String memberId, String message) {
        log.debug("Processing chat request for member: {}", memberId);
        try {
            return shebaChatClient.prompt()
                    .user(message)
                    // Tie this conversation to the member's unique session ID
                    .advisors(a -> a.param(CHAT_MEMORY_CONVERSATION_ID_KEY, memberId))
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("Error processing chat for member {}: {}", memberId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Streamed request using Server-Sent Events.
     * Highly recommended for UX with local Ollama (qwen2.5:7b can take 5-20 seconds to generate).
     * DELTA: Streaming immediately shows tokens to user, improving perceived performance.
     */
    public Flux<String> streamChat(String memberId, String message) {
        log.debug("Processing streaming chat request for member: {}", memberId);
        return shebaChatClient.prompt()
                .user(message)
                // Tie this conversation to the member's unique session ID
                .advisors(a -> a.param(CHAT_MEMORY_CONVERSATION_ID_KEY, memberId))
                .stream()
                .content()
                .doOnError(e -> log.error("Error streaming chat for member {}: {}", memberId, e.getMessage()))
                .onErrorResume(e -> Flux.just("I apologize, but I encountered an error. Please try again."));
    }
}
