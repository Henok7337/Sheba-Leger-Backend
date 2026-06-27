package com.shebaledger.core.chatbot.service;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.repository.MemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the chatbot's member-identifier resolution. Identity tokens carry the Identity
 * user id in the {@code userId} claim ({@code sub} is the phone number); the chatbot must resolve
 * the Core member via {@code findByIdentityUserId} so the financial tools key on the right member.
 */
class ShebaChatServiceTest {

    private final ChatClient chatClient = mock(ChatClient.class);
    private final MemberRepository memberRepository = mock(MemberRepository.class);
    private final ShebaChatService service = new ShebaChatService(chatClient, memberRepository);

    private Jwt jwt(String userIdClaim, String subject) {
        Instant now = Instant.now();
        Jwt.Builder b = Jwt.withTokenValue("token").header("alg", "none")
                .issuedAt(now).expiresAt(now.plusSeconds(600))
                .subject(subject)
                .claim("roles", List.of("MEMBER"));
        if (userIdClaim != null) {
            b.claim("userId", userIdClaim);
        }
        return b.build();
    }

    @Test
    void resolveMember_usesUserIdClaim() {
        UUID coreId = UUID.randomUUID();
        Member member = Member.builder().identityUserId("u-123").fullName("Abebe").build();
        member.setId(coreId);
        when(memberRepository.findByIdentityUserId("u-123")).thenReturn(Optional.of(member));

        Member resolved = service.resolveMember(jwt("u-123", "+251911000000"));

        assertNotNull(resolved);
        assertEquals(coreId, resolved.getId());
        verify(memberRepository).findByIdentityUserId("u-123");
    }

    @Test
    void resolveMember_returnsNullWhenNoMemberLinked() {
        when(memberRepository.findByIdentityUserId(anyString())).thenReturn(Optional.empty());
        assertNull(service.resolveMember(jwt("u-unknown", "+251911000000")));
    }

    @Test
    void buildSystemPrompt_includesRoleAndPreferredLanguage() {
        Member member = Member.builder().identityUserId("u-1").preferredLanguage(Member.Language.OROMO).build();
        String prompt = service.buildSystemPrompt(jwt("u-1", "+251911000000"), member);

        assertTrue(prompt.contains("ShebaBot"));
        assertTrue(prompt.contains("MEMBER"), "prompt should mention the caller's role");
        assertTrue(prompt.contains("oromo"), "prompt should localize to the member's preferred language");
    }
}
