package com.shebaledger.core.chatbot.config;

import com.shebaledger.core.chatbot.service.PersistentChatMemory;
import io.netty.channel.ChannelOption;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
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

    // DELTA: Registered advisors and functions at the ChatClient bean level for centralized management
    @Bean
    public ChatClient shebaChatClient(ChatClient.Builder builder,
                                      ChatMemory chatMemory,
                                      VectorStore vectorStore) {
        return builder
                .defaultSystem("You are ShebaBot, a financial assistant for Sheba Ledger VSLA groups. " +
                               "Always use your functions to fetch real-time financial data before answering member questions. " +
                               "Respond with empathy and in the member's preferred language.")
                // 1. Enable Chat Memory with dynamic conversation ID injection at runtime
                // 2. Enable RAG Pipeline: Grounds LLM in VSLA manuals, SRS, and SDS documents
                .defaultAdvisors(
                        new MessageChatMemoryAdvisor(chatMemory),
                        new QuestionAnswerAdvisor(vectorStore,
                                SearchRequest.builder()
                                        .topK(4)
                                        .similarityThreshold(0.75)
                                        .build())
                )
                // 3. Register custom financial functions so LLM can call them for real-time data
                // Make sure your @Bean or @Service inside MemberFinancialFunctions matches these names
                .defaultFunctions("getMemberBalance", "getLoanStatus", "getCreditScoreExplanation")
                .build();
    }
}