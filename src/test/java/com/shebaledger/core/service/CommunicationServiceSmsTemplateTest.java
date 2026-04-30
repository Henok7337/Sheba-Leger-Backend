package com.shebaledger.core.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.dto.request.SendSmsRequest;
import com.shebaledger.core.entity.SmsSendRecord;
import com.shebaledger.core.entity.SmsTemplate;
import com.shebaledger.core.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommunicationServiceSmsTemplateTest {

    @Mock private SmsTemplateRepository templateRepo;
    @Mock private UssdMenuRepository ussdMenuRepo;
    @Mock private MemberRepository memberRepo;
    @Mock private AuditService auditService;
    @Mock private SmsSendRecordRepository smsSendRecordRepository;
    @Mock private MeetingRepository meetingRepository;
    @Mock private LoanRepository loanRepository;

    private CommunicationService communicationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        communicationService = new CommunicationService(
                templateRepo,
                ussdMenuRepo,
                memberRepo,
                auditService,
                smsSendRecordRepository,
                objectMapper,
                meetingRepository,
                loanRepository
        );

        lenient().when(smsSendRecordRepository.save(any(SmsSendRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void sendTemplateSmsReturnsDisabledWhenAfricasTalkingIsUnavailable() {
        UUID templateId = UUID.randomUUID();
        SmsTemplate template = SmsTemplate.builder()
                .id(templateId)
                .templateName("meeting_reminder")
                .type(SmsTemplate.TemplateType.MEETING_REMINDER)
                .body("Dear {{memberName}}, reminder: your meeting is scheduled for {{meetingDateTime}}. - Sheba Ledger")
                .description("Meeting reminder")
                .active(true)
                .build();

        when(templateRepo.findById(templateId)).thenReturn(Optional.of(template));

        Map<String, Object> result = communicationService.sendSms(
                SendSmsRequest.builder()
                        .phoneNumbers(List.of("+251911111111"))
                        .templateId(templateId)
                        .templateVariables(Map.of(
                                "memberName", "Amanuel",
                                "meetingDateTime", "June 12, 2026"
                        ))
                        .build(),
                "system"
        );

        assertEquals("DISABLED", result.get("status"));
        assertTrue(String.valueOf(result.get("warning")).contains("Africa's Talking SMS service is not initialized"));
        assertEquals("Dear {{memberName}}, reminder: your meeting is scheduled for {{meetingDateTime}}. - Sheba Ledger", result.get("message"));
        assertEquals("Dear Amanuel, reminder: your meeting is scheduled for June 12, 2026. - Sheba Ledger", result.get("renderedMessage"));

        ArgumentCaptor<SmsSendRecord> recordCaptor = ArgumentCaptor.forClass(SmsSendRecord.class);
        org.mockito.Mockito.verify(smsSendRecordRepository, org.mockito.Mockito.atLeastOnce()).save(recordCaptor.capture());
        SmsSendRecord lastRecord = recordCaptor.getAllValues().getLast();
        assertEquals(SmsSendRecord.SmsSendStatus.DISABLED, lastRecord.getStatus());
        assertEquals("Africa's Talking SMS service is not initialized", lastRecord.getProviderResponse());
        assertNotNull(lastRecord.getCompletedAt());
    }
}

