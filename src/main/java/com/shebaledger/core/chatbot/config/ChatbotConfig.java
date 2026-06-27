package com.shebaledger.core.chatbot.config;

import com.shebaledger.core.chatbot.service.PersistentChatMemory;
import io.netty.channel.ChannelOption;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
@ConditionalOnProperty(prefix = "spring.ai", name = "enabled", havingValue = "true", matchIfMissing = false)
public class ChatbotConfig {

    // DELTA: Swapped InMemoryChatMemory for our new Persistent database-backed memory
    @Bean
    public ChatMemory chatMemory(PersistentChatMemory persistentChatMemory) {
        return persistentChatMemory;
    }

    @Bean
    @Primary
    public WebClient.Builder webClientBuilder() {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10_000)
                .responseTimeout(Duration.ofSeconds(90));

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient));
    }

    // DELTA: Registered advisors and functions at the ChatClient bean level for centralized management.
    // - MessageChatMemoryAdvisor: per-conversation memory (persisted via PersistentChatMemory).
    // - QuestionAnswerAdvisor: RAG retrieval from the pgvector knowledge base (no-op store when AI
    //   vectorstore is disabled, so this is always safe to register).
    // - defaultFunctions: the agentic financial tools defined in MemberFinancialFunctions, referenced
    //   by bean name so the model can fetch real-time balances/loans/credit scores.
    @Bean
    public ChatClient shebaChatClient(ChatClient.Builder builder,
                                      ChatMemory chatMemory,
                                      VectorStore vectorStore) {
        return builder
                .defaultSystem("You are ShebaBot, a financial assistant for Sheba Ledger VSLA groups. " +
                               "Always use your functions to fetch real-time financial data before answering member questions. " +
                               "Respond with empathy and in the member's preferred language.")
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .withConversationId("default-conversation")
                                .withOrder(0)
                                .build(),
                        new QuestionAnswerAdvisor(vectorStore)
                )
                .defaultFunctions("getMemberBalance", "getLoanStatus", "getCreditScoreExplanation")
                .build();
    }
}