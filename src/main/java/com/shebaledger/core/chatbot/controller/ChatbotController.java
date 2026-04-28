package com.shebaledger.core.chatbot.controller;

import com.shebaledger.core.chatbot.service.ShebaChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/chatbot")
@RequiredArgsConstructor
@Tag(name = "Chatbot", description = "Localized AI Assistant for VSLAs")
public class ChatbotController {

    private final ShebaChatService chatService;

    /**
     * Endpoint for the Flutter app to send messages to the AI.
     * It automatically uses the 'sub' (subject) claim from the JWT as the chatId.
     */
    @PostMapping("/ask")
    @Operation(summary = "Send a message to ShebaBot", 
               description = "Supports Amharic, Oromo, Tigrinya, and English.")
    public Map<String, String> ask(@RequestBody Map<String, String> request, 
                                   @AuthenticationPrincipal Jwt jwt) {
        
        // Extract the unique User ID from the JWT token
        String userId = jwt.getSubject();
        String userMessage = request.get("message");

        // Process the chat
        String aiResponse = chatService.chat(userId, userMessage);

        // Return as JSON for the Flutter client
        return Map.of(
            "response", aiResponse,
            "status", "success"
        );
    }
}
