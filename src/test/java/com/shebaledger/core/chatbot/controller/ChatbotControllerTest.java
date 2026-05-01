package com.shebaledger.core.chatbot.controller;

import com.shebaledger.core.chatbot.service.KnowledgeIngestionService;
import com.shebaledger.core.chatbot.service.ShebaChatService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatbotControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ShebaChatService chatService;

    @MockBean
    private ChatMemory chatMemory;

    @MockBean
    private KnowledgeIngestionService ingestionService;

    @Test
    @WithMockUser(username = "test-user")
    void ask_withValidRequest_returnsStreamingResponse() throws Exception {
        // Given
        String message = "What is my balance?";
        String sessionId = "session-123";
        String requestBody = String.format("{\"message\": \"%s\", \"sessionId\": \"%s\"}", message, sessionId);
        
        Flux<String> mockResponse = Flux.just("Your", " balance", " is", " 1000", " ETB");
        when(chatService.streamResponse(anyString(), any(), anyString()))
                .thenReturn(mockResponse);

        // When & Then
        mockMvc.perform(post("/api/v1/chatbot/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody)
                .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.TEXT_EVENT_STREAM_VALUE));
    }

    @Test
    @WithMockUser(username = "test-user")
    void ask_withEmptyMessage_returnsBadRequest() throws Exception {
        // Given
        String requestBody = "{\"message\": \"\", \"sessionId\": \"session-123\"}";

        // When & Then
        mockMvc.perform(post("/api/v1/chatbot/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody)
                .with(jwt()))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "test-user")
    void ask_withNullMessage_returnsBadRequest() throws Exception {
        // Given
        String requestBody = "{\"sessionId\": \"session-123\"}";

        // When & Then
        mockMvc.perform(post("/api/v1/chatbot/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody)
                .with(jwt()))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "test-user")
    void askStream_withValidRequest_returnsStreamingResponse() throws Exception {
        // Given
        String message = "Tell me about loans";
        String requestBody = String.format("{\"message\": \"%s\"}", message);
        
        Flux<String> mockResponse = Flux.just("Loans are", " available", " to", " VSLA members");
        when(chatService.streamChat(anyString(), any(), anyString()))
                .thenReturn(mockResponse);

        // When & Then
        mockMvc.perform(post("/api/v1/chatbot/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody)
                .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.TEXT_EVENT_STREAM_VALUE));
    }

    @Test
    @WithMockUser(username = "test-user")
    void askStream_withServiceError_returnsErrorMessage() throws Exception {
        // Given
        String message = "What is my balance?";
        String requestBody = String.format("{\"message\": \"%s\"}", message);
        
        Flux<String> mockResponse = Flux.error(new RuntimeException("Model error"));
        when(chatService.streamChat(anyString(), any(), anyString()))
                .thenReturn(mockResponse);

        // When & Then
        mockMvc.perform(post("/api/v1/chatbot/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody)
                .with(jwt()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "test-user")
    void getHistory_withValidUser_returnsChatHistory() throws Exception {
        // Given
        String userId = UUID.randomUUID().toString();
        List<org.springframework.ai.chat.messages.Message> mockHistory = List.of(
                new UserMessage("Hello"),
                new UserMessage("What's my balance?")
        );
        
        when(chatMemory.get(anyString(), any(Integer.class)))
                .thenReturn(mockHistory);

        // When & Then
        mockMvc.perform(get("/api/v1/chatbot/history")
                .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "test-user")
    void getHistory_withSessionId_returnsChatHistoryForSession() throws Exception {
        // Given
        String sessionId = "session-123";
        List<org.springframework.ai.chat.messages.Message> mockHistory = List.of(
                new UserMessage("Hello")
        );
        
        when(chatMemory.get(anyString(), any(Integer.class)))
                .thenReturn(mockHistory);

        // When & Then
        mockMvc.perform(get("/api/v1/chatbot/history")
                .param("sessionId", sessionId)
                .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "admin", roles = "SUPER_ADMIN")
    void triggerIngestion_withAdminRole_successfullyIngests() throws Exception {
        // Given
        // No mock needed - ingestionService is called successfully

        // When & Then
        mockMvc.perform(post("/api/v1/chatbot/admin/ingest")
                .with(jwt().authorities(org.springframework.security.core.authority.SimpleGrantedAuthority::new, "ROLE_SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("success"));
    }

    @Test
    @WithMockUser(username = "user", roles = "MEMBER")
    void triggerIngestion_withoutAdminRole_returnsForbidden() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/chatbot/admin/ingest")
                .with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "SUPER_ADMIN")
    void triggerIngestion_withIngestionError_returnsErrorResponse() throws Exception {
        // Given
        doThrow(new RuntimeException("Ingestion failed"))
                .when(ingestionService).ingest();

        // When & Then
        mockMvc.perform(post("/api/v1/chatbot/admin/ingest")
                .with(jwt().authorities(org.springframework.security.core.authority.SimpleGrantedAuthority::new, "ROLE_SUPER_ADMIN")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value("error"));
    }

    @Test
    void health_returnsSuccessStatus() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/chatbot/health"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("up"))
                .andExpect(jsonPath("$.service").value("ShebaBot AI Assistant"));
    }
}
