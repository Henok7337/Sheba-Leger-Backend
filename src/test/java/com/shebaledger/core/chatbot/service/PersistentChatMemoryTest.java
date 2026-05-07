package com.shebaledger.core.chatbot.service;

import com.shebaledger.core.entity.ChatHistory;
import com.shebaledger.core.repository.ChatHistoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(com.shebaledger.test.config.ChatbotTestConfig.class)
@ActiveProfiles("test")
@Transactional
class PersistentChatMemoryTest {

    @Autowired
    private PersistentChatMemory chatMemory;

    @Autowired
    private ChatHistoryRepository chatHistoryRepository;

    @Test
    void add_singleMessage_savesToDatabase() {
        // Given
        String conversationId = "test-conversation";
        Message message = new UserMessage("Hello");

        // When
        chatMemory.add(conversationId, message);

        // Then
        List<ChatHistory> history = chatHistoryRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        assertThat(history).hasSize(1);
        assertThat(history.get(0).getMessageType()).isEqualTo("USER");
        assertThat(history.get(0).getContent()).isEqualTo("Hello");
    }

    @Test
    void add_multipleMessages_savesAllToDatabase() {
        // Given
        String conversationId = "test-conversation";
        List<Message> messages = List.of(
                new UserMessage("Hello"),
                new AssistantMessage("Hi there!"),
                new UserMessage("How are you?")
        );

        // When
        chatMemory.add(conversationId, messages);

        // Then
        List<ChatHistory> history = chatHistoryRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        assertThat(history).hasSize(3);
        assertThat(history.get(0).getMessageType()).isEqualTo("USER");
        assertThat(history.get(1).getMessageType()).isEqualTo("ASSISTANT");
        assertThat(history.get(2).getMessageType()).isEqualTo("USER");
    }

    @Test
    void get_withLimit_returnsLastNMessages() {
        // Given
        String conversationId = "test-conversation";
        List<Message> messages = List.of(
                new UserMessage("Message 1"),
                new AssistantMessage("Response 1"),
                new UserMessage("Message 2"),
                new AssistantMessage("Response 2"),
                new UserMessage("Message 3")
        );
        chatMemory.add(conversationId, messages);

        // When
        List<Message> retrieved = chatMemory.get(conversationId, 100);

        // Then
        assertThat(retrieved).hasSize(5);
        assertThat(retrieved.get(0).getContent()).isEqualTo("Message 1");
        assertThat(retrieved.get(1).getContent()).isEqualTo("Response 1");
        assertThat(retrieved.get(2).getContent()).isEqualTo("Message 2");
    }

    @Test
    void get_withLimitExceedingHistory_returnsAllMessages() {
        // Given
        String conversationId = "test-conversation";
        List<Message> messages = List.of(
                new UserMessage("Message 1"),
                new AssistantMessage("Response 1")
        );
        chatMemory.add(conversationId, messages);

        // When
        List<Message> retrieved = chatMemory.get(conversationId, 100);

        // Then
        assertThat(retrieved).hasSize(2);
    }

    @Test
    void clear_removesAllMessagesForConversation() {
        // Given
        String conversationId = "test-conversation";
        chatMemory.add(conversationId, new UserMessage("Hello"));

        // When
        chatMemory.clear(conversationId);

        // Then
        List<ChatHistory> history = chatHistoryRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        assertThat(history).isEmpty();
    }

    @Test
    void get_differentConversations_returnsSeparateHistories() {
        // Given
        String conversationId1 = "conversation-1";
        String conversationId2 = "conversation-2";
        chatMemory.add(conversationId1, new UserMessage("Hello 1"));
        chatMemory.add(conversationId2, new UserMessage("Hello 2"));

        // When
        List<Message> history1 = chatMemory.get(conversationId1, 100);
        List<Message> history2 = chatMemory.get(conversationId2, 100);

        // Then
        assertThat(history1).hasSize(1);
        assertThat(history2).hasSize(1);
        assertThat(history1.get(0).getContent()).isEqualTo("Hello 1");
        assertThat(history2.get(0).getContent()).isEqualTo("Hello 2");
    }
}