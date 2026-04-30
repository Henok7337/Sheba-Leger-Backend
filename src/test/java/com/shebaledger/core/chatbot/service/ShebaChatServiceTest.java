package com.shebaledger.core.chatbot.service;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.repository.MemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test") // Uses application-test.yml
class ShebaChatServiceTest {

    @Autowired
    private ShebaChatService shebaChatService;

    @Autowired
    private MemberRepository memberRepository;

    // Mocking the vector store to avoid needing Postgres pgvector running during pure unit tests
    @MockBean
    private VectorStore vectorStore;

    @MockBean
    private ChatClient chatClient;

    @Test
    void contextLoadsAndServiceIsInitialized() {
        // DELTA: Ensures the chatbot module wires correctly without throwing UnsatisfiedDependencyException
        assertThat(shebaChatService).isNotNull();
    }

    @Test
    void buildSystemPrompt_withValidMember_returnsLocalizedPrompt() {
        // Given
        UUID memberId = UUID.randomUUID();
        Member member = Member.builder()
                .id(memberId)
                .preferredLanguage(Member.Language.AMHARIC)
                .fullName("Test User")
                .build();
        memberRepository.save(member);

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("sub", memberId.toString())
                .claim("name", "Test User")
                .claim("role", "member")
                .build();

        // When
        String prompt = shebaChatService.buildSystemPrompt(jwt);

        // Then
        assertThat(prompt).contains("Test User");
        assertThat(prompt).contains("amharic");
        assertThat(prompt).contains("ShebaBot");
    }

    @Test
    void buildSystemPrompt_withEnglishLanguage_returnsEnglishPrompt() {
        // Given
        UUID memberId = UUID.randomUUID();
        Member member = Member.builder()
                .id(memberId)
                .preferredLanguage(Member.Language.ENGLISH)
                .fullName("Test User")
                .build();
        memberRepository.save(member);

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("sub", memberId.toString())
                .claim("name", "Test User")
                .claim("role", "member")
                .build();

        // When
        String prompt = shebaChatService.buildSystemPrompt(jwt);

        // Then
        assertThat(prompt).contains("english");
    }

    @Test
    void buildSystemPrompt_withoutMember_returnsDefaultLanguage() {
        // Given
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("sub", UUID.randomUUID().toString())
                .claim("name", "Test User")
                .claim("role", "member")
                .build();

        // When
        String prompt = shebaChatService.buildSystemPrompt(jwt);

        // Then
        assertThat(prompt).contains("amharic"); // default
    }

    @Test
    void chat_withValidInput_returnsResponse() {
        // Given
        String conversationId = "test-conversation";
        String message = "What is my balance?";
        String expectedResponse = "Your balance is 1000 ETB";

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("sub", UUID.randomUUID().toString())
                .claim("name", "Test User")
                .build();

        ChatResponse mockResponse = ChatResponse.builder()
                .result(expectedResponse)
                .build();

        when(chatClient.prompt(any(Prompt.class)))
                .thenReturn(ChatClient.ChatClientRequestSpec.builder()
                        .call(() -> mockResponse));

        // When
        String response = shebaChatService.chat(conversationId, jwt, message);

        // Then
        assertThat(response).isEqualTo(expectedResponse);
    }

    @Test
    void streamChat_withValidInput_returnsFlux() {
        // Given
        String conversationId = "test-conversation";
        String message = "What is my balance?";

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("sub", UUID.randomUUID().toString())
                .claim("name", "Test User")
                .build();

        Flux<String> mockFlux = Flux.just("Your", " balance", " is", " 1000", " ETB");

        when(chatClient.prompt(any(Prompt.class)))
                .thenReturn(ChatClient.ChatClientRequestSpec.builder()
                        .stream(() -> mockFlux));

        // When
        Flux<String> responseFlux = shebaChatService.streamChat(conversationId, jwt, message);

        // Then
        StepVerifier.create(responseFlux)
                .expectNext("Your")
                .expectNext(" balance")
                .expectNext(" is")
                .expectNext(" 1000")
                .expectNext(" ETB")
                .verifyComplete();
    }
}