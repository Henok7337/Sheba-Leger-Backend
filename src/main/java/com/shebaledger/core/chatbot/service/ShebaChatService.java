package com.shebaledger.core.chatbot.service;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.repository.MemberRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.stream.Collectors;

@Slf4j
@Service
@ConditionalOnProperty(prefix = "spring.ai", name = "enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class ShebaChatService {

    private static final String CHAT_MEMORY_CONVERSATION_ID_KEY = "conversationId";

    private final ChatClient shebaChatClient;
    private final MemberRepository memberRepository;

    /**
     * Standard blocking request. Waits for the full response from Ollama.
     * DELTA: Injecting memberId into advisor context for per-user session isolation.
     * RAG and function calling are pre-configured in ChatbotConfig.java bean.
     */
    public String chat(String conversationId, Jwt jwt, String message) {
        log.debug("Processing chat request for conversation: {}", conversationId);
        Member member = resolveMember(jwt);
        String memberId = member != null ? member.getId().toString() : null;
        try {
            return shebaChatClient.prompt()
                    .system(buildSystemPrompt(jwt, member))
                    .user(message)
                    // Tie this conversation to the member's unique session ID and memberId for function schema
                    .advisors(a -> a.param(CHAT_MEMORY_CONVERSATION_ID_KEY, conversationId)
                            .param("memberId", memberId))
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("Error processing chat for conversation {}: {}", conversationId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Streamed request using Server-Sent Events.
     * Highly recommended for UX with local Ollama (qwen2.5:7b can take 5-20 seconds to generate).
     * DELTA: Streaming immediately shows tokens to user, improving perceived performance.
     */
    public Flux<String> streamChat(String conversationId, Jwt jwt, String message) {
        log.debug("Processing streaming chat request for conversation: {}", conversationId);
        Member member = resolveMember(jwt);
        String memberId = member != null ? member.getId().toString() : null;
        return shebaChatClient.prompt()
                .system(buildSystemPrompt(jwt, member))
                .user(message)
                // Tie this conversation to the member's unique session ID and memberId for function schema
                .advisors(a -> a.param(CHAT_MEMORY_CONVERSATION_ID_KEY, conversationId)
                        .param("memberId", memberId))
                .stream()
                .content()
                .doOnError(e -> log.error("Error streaming chat for conversation {}: {}", conversationId, e.getMessage()))
                .onErrorResume(e -> Flux.just("I apologize, but I encountered an error. Please try again."));
    }

    public Flux<String> streamResponse(String conversationId, Jwt jwt, String message) {
        return streamChat(conversationId, jwt, message);
    }

    /**
     * Resolves the Core {@link Member} for the authenticated caller. Identity tokens carry the
     * Identity user id in the {@code userId} claim ({@code sub} is the phone number), and the Core
     * links members to that id via {@link MemberRepository#findByIdentityUserId(String)} — the same
     * contract the meeting flow uses. Returns {@code null} when no Core member is linked yet.
     */
    Member resolveMember(Jwt jwt) {
        String identityUserId = firstNonBlank(
                jwt.getClaimAsString("userId"),
                jwt.getClaimAsString("user_id"),
                jwt.getSubject());
        if (identityUserId == null || identityUserId.isBlank()) {
            return null;
        }
        return memberRepository.findByIdentityUserId(identityUserId).orElse(null);
    }

    String buildSystemPrompt(Jwt jwt, Member member) {
        String name = firstNonBlank(
                jwt.getClaimAsString("name"),
                jwt.getClaimAsString("preferred_username"),
                jwt.getSubject());

        String role = extractRole(jwt);
        String language = member != null && member.getPreferredLanguage() != null
                ? member.getPreferredLanguage().name().toLowerCase()
                : "amharic";

        return "You are ShebaBot, a financial assistant for Sheba Ledger VSLA groups. " +
                "The current authenticated user is " + name + " with role " + role + ". " +
                "When calling member financial functions, always use the authenticated user's memberId and do not fetch data for any other member. " +
                "Always use your functions to fetch real-time financial data before answering. " +
                "Respond with empathy and in the member's preferred language: " + language + ".";
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String extractRole(Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        if (role != null && !role.isBlank()) {
            return role;
        }

        Object rolesClaim = jwt.getClaim("roles");
        if (rolesClaim instanceof String roleString && !roleString.isBlank()) {
            return roleString;
        }
        if (rolesClaim instanceof Collection<?> roleCollection) {
            return roleCollection.stream()
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
        }

        String scope = jwt.getClaimAsString("scope");
        return (scope != null && !scope.isBlank()) ? scope : "member";
    }
}
