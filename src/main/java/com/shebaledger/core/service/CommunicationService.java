package com.shebaledger.core.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.dto.request.CreateSmsTemplateRequest;
import com.shebaledger.core.dto.request.SendSmsRequest;
import com.shebaledger.core.dto.request.UssdResponseRequest;
import com.shebaledger.core.dto.response.SmsInboxResponse;
import com.shebaledger.core.dto.response.SmsSendRecordResponse;
import com.shebaledger.core.dto.response.SmsTemplateResponse;
import com.shebaledger.core.dto.response.UssdMenuResponse;
import com.shebaledger.core.entity.*;
import com.shebaledger.core.repository.*;
import jakarta.persistence.EntityNotFoundException;
import com.africastalking.AfricasTalking;
import com.africastalking.SmsService;
import jakarta.annotation.PostConstruct;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.URI;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Communication Hub: SMS notifications and USSD menu management.
 *
 * <h3>USSD flow (Africa's Talking)</h3>
 * <pre>
 *   Member dials *384*12345# → AT callback POST → /v1/communication/ussd/callback
 *   → handleUssdCallback() → returns CON <menu text> (continue)
 *                                   or END <result text>  (terminate session)
 * </pre>
 * <h3>SMS templates</h3>
 * Templates support variable substitution via {@code {{varName}}} placeholders.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CommunicationService {
    private final SmsTemplateRepository templateRepo;
    private final UssdMenuRepository ussdMenuRepo;
    private final MemberRepository memberRepo;
    private final AuditService auditService;
    private final SmsSendRecordRepository smsSendRecordRepository;
    private final ObjectMapper objectMapper;
    private final MeetingRepository meetingRepository;
    private final LoanRepository loanRepository;
    @Value("${africas-talking.api-key}")
    private String atApiKey;
    @Value("${africas-talking.username}")
    private String atUsername;
    @Value("${africas-talking.sender-id}")
    private String senderId;
    @Value("${africas-talking.host-override:api.sandbox.africastalking.com}")
    private String hostOverride;
    @Autowired(required = false)
    private SmsService smsService;

    private static final List<DefaultSmsTemplate> REQUIRED_DEFAULT_SMS_TEMPLATES = List.of(
            new DefaultSmsTemplate(
                    "meeting_reminder",
                    SmsTemplate.TemplateType.MEETING_REMINDER,
                    "Dear {{memberName}}, reminder: your meeting is scheduled for {{meetingDateTime}}. - Sheba Ledger",
                    "Automatic trigger: 24 hours before scheduled meeting"
            ),
            new DefaultSmsTemplate(
                    "loan_repayment_due",
                    SmsTemplate.TemplateType.REPAYMENT_REMINDER,
                    "Dear {{memberName}}, your loan repayment of {{amount}} ETB is due on {{dueDate}}. Please repay on time. - Sheba Ledger",
                    "Automatic trigger: 3 days before due date"
            ),
            new DefaultSmsTemplate(
                    "contribution_confirmation",
                    SmsTemplate.TemplateType.CONTRIBUTION_CONFIRM,
                    "Hi {{memberName}}, your contribution of {{amount}} ETB was received successfully. New balance: {{balance}} ETB. - Sheba Ledger",
                    "Trigger: immediately after successful transaction"
            ),
            new DefaultSmsTemplate(
                    "security_alert",
                    SmsTemplate.TemplateType.FRAUD_ALERT,
                    "SECURITY ALERT: suspicious activity was detected on your account. If this was not you, contact support immediately. - Sheba Ledger",
                    "Trigger: suspicious activity detected"
            )
    );
    private static final Set<String> AT_SUCCESS_STATUS_TOKENS = Set.of(
            "SUCCESS", "SENT", "QUEUED", "ACCEPTED", "SUBMITTED"
    );
    private static final Set<String> AT_FAILURE_STATUS_TOKENS = Set.of(
            "FAIL", "FAILED", "REJECTED", "INVALID", "UNDELIVERABLE"
    );

    @PostConstruct
    void initAfricasTalking() {
        if (smsService != null) {
            return;
        }
        if (atApiKey == null || atApiKey.isBlank()) {
            log.warn("Africa's Talking API key is not configured; SMS and USSD features will remain disabled in this profile.");
            return;
        }
        if (atUsername == null || atUsername.isBlank()) {
            log.warn("Africa's Talking username is not configured; SMS and USSD features will remain disabled in this profile.");
            return;
        }
        try {
            AfricasTalking.hostOverride = normalizeAfricasTalkingHostOverride(hostOverride);
            AfricasTalking.initialize(atUsername, atApiKey);
            smsService = AfricasTalking.getService(SmsService.class);
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Failed to initialize Africa's Talking SMS client. Verify AT_API_KEY, AT_USERNAME, AT_HOST_OVERRIDE, and AT_SENDER_ID configuration.",
                    ex
            );
        }
    }

    private boolean isAfricasTalkingSmsEnabled() {
        return smsService != null;
    }

    private void validateAfricasTalkingConfiguration() {
        if (atUsername == null || atUsername.isBlank()) {
            throw new IllegalStateException("Africa's Talking username is not configured. Set AT_USERNAME.");
        }
        if (atApiKey == null || atApiKey.isBlank()) {
            throw new IllegalStateException("Africa's Talking API key is not configured. Set AT_API_KEY to a valid key from your Africa's Talking account.");
        }
    }

    /* ================================================================== */
    /*  SMS                                                                */
    /* ================================================================== */
    /**
     * Sends an SMS to one or more phone numbers.
     * Supports direct message body or template-based rendering.
     */
    public Map<String, Object> sendSms(SendSmsRequest req, String actorId) {
        List<String> phoneNumbers = req.getPhoneNumbers() == null ? List.of() : req.getPhoneNumbers();
        Map<String, Object> result = sendSmsInternal(phoneNumbers, req.getMessage(), req.getTemplateId(), req.getTemplateVariables(), actorId);
        if (req.getLocationId() != null) {
            result.put("locationId", req.getLocationId());
        }
        return result;
    }

    /**
     * Sends a template-based SMS to a member.
     */
    public void sendTemplateSms(Member member, SmsTemplate.TemplateType type, Map<String, String> vars) {
        if (member == null || member.getPhoneNumber() == null || member.getPhoneNumber().isBlank()) {
            log.warn("Cannot send SMS: member or phone number is missing");
            return;
        }

        SmsTemplate template = templateRepo.findFirstByTypeAndActiveTrue(type)
                .orElse(null);

        if (template == null) {
            log.warn("No active template found for type: {}", type);
            return;
        }

        sendSmsInternal(List.of(member.getPhoneNumber()), null, template.getId(), vars, "SYSTEM");
    }

    /**
     * Sends meeting reminders to all members of groups having a meeting in ~24 hours.
     */
    @Transactional
    public void sendMeetingReminders() {
        ensureRequiredDefaultSmsTemplates();
        Instant now = Instant.now();
        Instant targetStart = now.plus(23, ChronoUnit.HOURS);
        Instant targetEnd = now.plus(25, ChronoUnit.HOURS);

        log.info("Sending meeting reminders for meetings scheduled between {} and {}", targetStart, targetEnd);
        List<Meeting> upcoming = meetingRepository.findScheduledBetween(targetStart, targetEnd);
        log.info("Found {} upcoming meetings", upcoming.size());

        for (Meeting meeting : upcoming) {
            VSLAGroup group = meeting.getGroup();
            List<Member> members = memberRepo.findByGroup_Id(group.getId());
            for (Member member : members) {
                sendTemplateSms(member, SmsTemplate.TemplateType.MEETING_REMINDER, Map.of(
                        "memberName", member.getFullName(),
                        "meetingDateTime", formatMeetingDateTime(meeting.getScheduledAt())
                ));
            }
        }
    }

    /**
     * Sends loan repayment reminders for loans due in ~3 days.
     */
    @Transactional
    public void sendRepaymentReminders() {
        Instant now = Instant.now();
        Instant targetStart = now.plus(2, ChronoUnit.DAYS).plus(23, ChronoUnit.HOURS);
        Instant targetEnd = now.plus(3, ChronoUnit.DAYS).plus(1, ChronoUnit.HOURS);

        log.info("Sending repayment reminders for loans due between {} and {}", targetStart, targetEnd);
        List<Loan> upcoming = loanRepository.findUpcomingRepayments(targetStart, targetEnd);

        for (Loan loan : upcoming) {
            Member member = loan.getMember();
            BigDecimal remaining = loan.getPrincipal().add(loan.getInterestAccrued()).subtract(loan.getAmountRepaid());
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) continue;

            sendTemplateSms(member, SmsTemplate.TemplateType.REPAYMENT_REMINDER, Map.of(
                    "memberName", member.getFullName(),
                    "amount", remaining.toString(),
                    "dueDate", loan.getDueDate().toString()
            ));
        }
    }

    private Map<String, Object> sendSmsInternal(List<String> phoneNumbers, String directMessage, UUID templateId, Map<String, String> vars, String actorId) {
        SmsSendRecord record = SmsSendRecord.builder()
                .actorId(actorId)
                .templateId(templateId)
                .recipientCount(phoneNumbers.size())
                .recipientNumbersJson(toJson(phoneNumbers))
                .templateVariablesJson(toJson(vars))
                .provider("AFRICAS_TALKING")
                .status(SmsSendRecord.SmsSendStatus.IN_PROGRESS)
                .startedAt(Instant.now())
                .build();
        record = smsSendRecordRepository.save(record);

        String body = directMessage;
        String responseMessage = directMessage;
        Map<String, Object> result = new HashMap<>();
        result.put("recipients", phoneNumbers.size());
        try {
            if (templateId != null && (directMessage == null || directMessage.isBlank())) {
                SmsTemplate template = resolveTemplate(templateId);
                record.setTemplateId(template.getId());
                record.setTemplateName(template.getTemplateName());
                record.setTemplateType(template.getType().name());
                responseMessage = template.getBody();
                body = renderTemplate(template, vars);
            }

            if (body == null || body.isBlank()) {
                throw new IllegalArgumentException("SMS body is empty");
            }

            result.put("renderedMessage", body);
            record.setRenderedMessage(body);
            // Re-build snapshot with rendered message
            SendSmsRequest snapshotReq = new SendSmsRequest();
            snapshotReq.setPhoneNumbers(phoneNumbers);
            snapshotReq.setMessage(directMessage);
            snapshotReq.setTemplateId(templateId);
            snapshotReq.setTemplateVariables(vars);

            record.setRequestSnapshotJson(toJson(buildRequestSnapshot(snapshotReq, body, record.getTemplateName(), record.getTemplateType())));
            record = smsSendRecordRepository.save(record);

            if (!isAfricasTalkingSmsEnabled()) {
                String disabledMessage = "Africa's Talking SMS service is not initialized";
                record.setStatus(SmsSendRecord.SmsSendStatus.DISABLED);
                record.setProviderResponse(disabledMessage);
                record.setCompletedAt(Instant.now());
                smsSendRecordRepository.save(record);

                result.put("status", "DISABLED");
                result.put("warning", disabledMessage + ". Configure AT_API_KEY and AT_USERNAME to enable outbound SMS.");
                result.put("message", responseMessage);
                return result;
            }

            List<com.africastalking.sms.Recipient> providerResponse = sendViaAfricasTalking(body, phoneNumbers);
            record.setStatus(SmsSendRecord.SmsSendStatus.SENT);
            record.setProviderResponse(providerResponse == null ? null : providerResponse.toString());
            record.setCompletedAt(Instant.now());
            smsSendRecordRepository.save(record);

            result.put("message", responseMessage);
            result.put("status", "SENT");
            if (!"SYSTEM".equals(actorId)) {
                try {
                    auditService.log(actorId, "SMS_SENT", "Communication", null, null, "To: " + phoneNumbers);
                } catch (Exception auditEx) {
                    log.warn("SMS was sent but audit logging failed: {}", auditEx.getMessage(), auditEx);
                    result.put("warning", "SMS sent successfully, but audit logging failed.");
                }
            }
        } catch (Exception ex) {
            log.error("SMS send failed: {}", ex.getMessage());
            try {
                record.setStatus(SmsSendRecord.SmsSendStatus.FAILED);
                record.setErrorDetail(ex.getMessage());
                record.setCompletedAt(Instant.now());
                smsSendRecordRepository.save(record);
            } catch (Exception saveEx) {
                log.error("Failed to persist failure status for SMS record: {}", saveEx.getMessage());
            }
            result.put("status", "FAILED");
            result.put("error", ex.getMessage());
        }
        result.put("message", responseMessage);
        return result;
    }

    private List<com.africastalking.sms.Recipient> sendViaAfricasTalking(String message, List<String> recipients) throws IOException, InterruptedException {
        if (smsService == null) {
            throw new IOException("Africa's Talking SMS service is not initialized");
        }
        String[] recipientArray = recipients.stream()
                .map(CommunicationService::normalizeEthiopianPhoneNumber)
                .toArray(String[]::new);
        List<com.africastalking.sms.Recipient> response;
        // Africa's Talking sandbox does not deliver to the SMS simulator when a custom
        // sender ID / short code is supplied: the API accepts the message and returns
        // "Success", but it is never shown in the simulator. Only attach the sender ID
        // for the live/production username; in sandbox send with the default sender.
        boolean sandbox = atUsername != null && atUsername.trim().equalsIgnoreCase("sandbox");
        if (!sandbox && senderId != null && !senderId.isBlank()) {
            response = smsService.send(message, senderId, recipientArray, true);
        } else {
            response = smsService.send(message, recipientArray, true);
        }

        if (response == null || response.isEmpty()) {
            log.warn("Africa's Talking SMS API returned no recipient delivery details for {} recipient(s); treating as accepted", recipients.size());
            return response;
        }

        boolean hasAcceptedStatus = response.stream()
                .map(r -> normalizeProviderStatus(r.status))
                .filter(Objects::nonNull)
                .anyMatch(this::containsAnySuccessToken);

        boolean hasExplicitFailureStatus = response.stream()
                .map(r -> normalizeProviderStatus(r.status))
                .filter(Objects::nonNull)
                .anyMatch(this::containsAnyFailureToken);

        if (!hasAcceptedStatus && hasExplicitFailureStatus) {
            throw new IOException("Africa's Talking SMS API reported failure statuses: " + response);
        }

        if (!hasAcceptedStatus) {
            log.warn("Africa's Talking SMS API returned non-standard statuses, treating as accepted: {}", response);
        }
        return response;
    }

    /**
     * Normalises a phone number to E.164 international form for Africa's Talking, which only
     * accepts numbers in the {@code +<country><number>} format. Ethiopian mobile numbers are
     * accepted in any common form and converted to {@code +251...}, covering BOTH the
     * Ethio Telecom ({@code 9}) and Safaricom Ethiopia ({@code 7}) prefixes — e.g.
     * {@code 0911234567}, {@code 0711234567}, {@code 251911234567}, {@code +251 9 11 23 45 67}
     * all normalise to {@code +2519XXXXXXXX} / {@code +2517XXXXXXXX}. Numbers already in
     * international form are preserved; anything unrecognised is passed through unchanged so the
     * provider can validate it.
     */
    static String normalizeEthiopianPhoneNumber(String raw) {
        if (raw == null) {
            return null;
        }
        String digits = raw.trim().replaceAll("[\\s()\\-.]", "");
        if (digits.isEmpty()) {
            return raw;
        }
        if (digits.startsWith("+")) {
            return digits;
        }
        if (digits.startsWith("00")) {
            return "+" + digits.substring(2);
        }
        if (digits.startsWith("251")) {
            return "+" + digits;
        }
        if (digits.startsWith("0") && digits.length() == 10) {
            return "+251" + digits.substring(1);
        }
        if (digits.length() == 9 && (digits.startsWith("9") || digits.startsWith("7"))) {
            return "+251" + digits;
        }
        return digits;
    }

    private String normalizeProviderStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return status.trim().toUpperCase(Locale.ROOT);
    }

    private boolean containsAnySuccessToken(String status) {
        return AT_SUCCESS_STATUS_TOKENS.stream().anyMatch(status::contains);
    }

    private boolean containsAnyFailureToken(String status) {
        return AT_FAILURE_STATUS_TOKENS.stream().anyMatch(status::contains);
    }

    /**
     * Broadcasts an SMS to all active members of a VSLA group.
     */
    public Map<String, Object> broadcastToGroup(UUID groupId, UUID templateId, Map<String, String> vars, String actorId) {
        List<Member> members = memberRepo.findByGroup_Id(groupId);
        List<String> phones = members.stream().map(Member::getPhoneNumber).collect(Collectors.toList());
        if (phones.isEmpty()) {
            return Map.of("status", "NO_RECIPIENTS", "count", 0);
        }
        return sendSms(SendSmsRequest.builder()
                .phoneNumbers(phones)
                .templateId(templateId)
                .templateVariables(vars)
                .build(), actorId);
    }

    /* ================================================================== */
    /*  SMS Templates                                                      */
    /* ================================================================== */
    @Transactional
    public SmsTemplateResponse createTemplate(CreateSmsTemplateRequest req, String actorId) {
        if (templateRepo.findByTemplateName(req.getTemplateName()).isPresent()) {
            throw new IllegalArgumentException("Template name already exists: " + req.getTemplateName());
        }
        SmsTemplate template = SmsTemplate.builder().templateName(req.getTemplateName()).type(parseTemplateType(req.getType())).body(req.getBody()).description(req.getDescription()).active(true).build();
        template = templateRepo.save(template);
        auditService.log(actorId, "SMS_TEMPLATE_CREATED", "SmsTemplate", template.getId(), null, null);
        return toTemplateResponse(template);
    }

    @Transactional
    public SmsTemplateResponse updateTemplate(UUID templateId, CreateSmsTemplateRequest req, String actorId) {
        SmsTemplate template = templateRepo.findById(templateId).orElseThrow(() -> new NoSuchElementException("Template not found: " + templateId));
        String pre = template.getBody();
        template.setTemplateName(req.getTemplateName());
        template.setBody(req.getBody());
        template.setDescription(req.getDescription());
        if (req.getType() != null) template.setType(parseTemplateType(req.getType()));
        template = templateRepo.save(template);
        auditService.log(actorId, "SMS_TEMPLATE_UPDATED", "SmsTemplate", templateId, pre, template.getBody());
        return toTemplateResponse(template);
    }

    @Transactional
    public SmsTemplateResponse activateTemplate(UUID templateId, String actorId) {
        return setTemplateActiveState(templateId, true, actorId, "SMS_TEMPLATE_ACTIVATED");
    }

    @Transactional
    public SmsTemplateResponse deactivateTemplate(UUID templateId, String actorId) {
        return setTemplateActiveState(templateId, false, actorId, "SMS_TEMPLATE_DEACTIVATED");
    }

    public List<SmsTemplateResponse> getAllTemplates() {
        ensureRequiredDefaultSmsTemplates();
        return templateRepo.findAll().stream().map(this::toTemplateResponse).collect(Collectors.toList());
    }

    public List<SmsTemplateResponse> getActiveTemplates() {
        return templateRepo.findByActiveTrue().stream().map(this::toTemplateResponse).collect(Collectors.toList());
    }

    public SmsTemplateResponse getActiveTemplateByType(String rawType) {
        SmsTemplate.TemplateType type = parseTemplateType(rawType);
        return templateRepo.findFirstByTypeAndActiveTrue(type)
                .map(this::toTemplateResponse)
                .orElseThrow(() -> new NoSuchElementException("No active template found for type: " + type));
    }

    public SmsTemplateResponse getTemplateById(UUID templateId) {
        return templateRepo.findById(templateId).map(this::toTemplateResponse).orElseThrow(() -> new NoSuchElementException("Template not found: " + templateId));
    }

    @Transactional
    public void deleteTemplate(UUID templateId, String actorId) {
        SmsTemplate t = templateRepo.findById(templateId).orElseThrow(() -> new NoSuchElementException("Template not found: " + templateId));
        templateRepo.delete(t);
        auditService.log(actorId, "SMS_TEMPLATE_DELETED", "SmsTemplate", templateId, null, null);
    }

    /* ================================================================== */
    /*  USSD                                                                */
    /* ================================================================== */
    /**
     * Handles callback from Africa's Talking USSD gateway.
     * Returns a response string prefixed with "CON " (continue session)
     * or "END " (terminate session).
     */
    public String handleUssdCallback(UssdResponseRequest req) {
        String sessionId = req.getSessionId();
        String phoneNumber = req.getPhoneNumber();
        String text = req.getText() != null ? req.getText().trim() : "";
        log.info("USSD callback — session:{} phone:{} text:'{}'", sessionId, maskPhoneNumber(phoneNumber), text);
        // Identify member
        Optional<Member> member = memberRepo.findByPhoneNumber(phoneNumber);
        // Root menu — no input yet
        if (text.isEmpty()) {
            return buildRootMenu();
        }
        String[] levels = text.split("\\*");
        String lastInput = levels[levels.length - 1];
        // Level 1: main menu selection
        if (levels.length == 1) {
            return handleMainMenuSelection(lastInput);
        }
        // Level 2: sub-menu selection
        if (levels.length == 2) {
            return handleSubMenuSelection(levels[0], lastInput, member.orElse(null));
        }
        return "END Invalid selection. Please try again.";
    }

    public List<UssdMenuResponse> getUssdMenus() {
        return ussdMenuRepo.findByActiveTrue().stream().map(this::toMenuResponse).collect(Collectors.toList());
    }

    public Page<SmsSendRecordResponse> getSmsHistory(int page, int size) {
        return smsSendRecordRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size)).map(this::toSmsRecordResponse);
    }

    private static String maskPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            return "UNKNOWN";
        }
        String normalized = phoneNumber.replaceAll("\\s+", "");
        int length = normalized.length();
        if (length <= 4) {
            return "****";
        }
        int prefixLength = Math.min(4, length - 4);
        return normalized.substring(0, prefixLength) + "****" + normalized.substring(length - 2);
    }

    /**
     * Fetch messages from Africa's Talking inbox.
     *
     * @param lastReceivedId The id of the message that you last processed. Default is 0.
     * @return SmsInboxResponse containing the messages.
     */
    public SmsInboxResponse fetchInboxMessages(String lastReceivedId) {
        String lastId = (lastReceivedId == null || lastReceivedId.isEmpty()) ? "0" : lastReceivedId;
        String baseUrl = hostOverride.startsWith("http") ? hostOverride : "https://" + hostOverride;
        String url = baseUrl + "/version1/messaging?username=" + atUsername + "&lastReceivedId=" + lastId;
        log.info("Fetching SMS inbox from Africa's Talking: {}", url);
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).header("Accept", "application/json").header("apiKey", atApiKey).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("Failed to fetch messages from Africa's Talking. Status: {}, Body: {}", response.statusCode(), response.body());
                throw new SmsInboxFetchException("Failed to fetch messages from Africa's Talking. Status: " + response.statusCode());
            }
            return objectMapper.readValue(response.body(), SmsInboxResponse.class);
        } catch (IOException | InterruptedException e) {
            log.error("Error communicating with Africa's Talking API", e);
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
                throw new SmsInboxFetchException("Africa's Talking inbox fetch interrupted", e);
            }
            throw new SmsInboxFetchException("Error communicating with Africa's Talking API", e);
        }
    }

    public static class SmsInboxFetchException extends RuntimeException {
        public SmsInboxFetchException(String message) {
            super(message);
        }

        public SmsInboxFetchException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    @Transactional
    public void deleteSmsHistory(UUID id, String actorId) {
        SmsSendRecord record = smsSendRecordRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("SMS Record not found with id: " + id));
        smsSendRecordRepository.delete(record);
        auditService.log(actorId, "DELETE_SMS_RECORD", "SMS_SEND_RECORD", id,
                record.getRecipientNumbersJson(), null);
    }

    private SmsSendRecordResponse toSmsRecordResponse(SmsSendRecord r) {
        return SmsSendRecordResponse.builder().id(r.getId()).actorId(r.getActorId()).templateId(r.getTemplateId()).templateName(r.getTemplateName()).templateType(r.getTemplateType()).status(r.getStatus()).recipientCount(r.getRecipientCount()).renderedMessage(r.getRenderedMessage()).provider(r.getProvider()).startedAt(r.getStartedAt()).completedAt(r.getCompletedAt()).createdAt(r.getCreatedAt()).build();
    }

    @Transactional
    public UssdMenuResponse createUssdMenu(UssdMenu menu, String actorId) {
        menu = ussdMenuRepo.save(menu);
        auditService.log(actorId, "USSD_MENU_CREATED", "UssdMenu", menu.getId(), null, null);
        return toMenuResponse(menu);
    }

    @Transactional
    public UssdMenuResponse updateUssdMenu(UUID menuId, UssdMenu updated, String actorId) {
        UssdMenu existing = ussdMenuRepo.findById(menuId).orElseThrow(() -> new NoSuchElementException("Menu not found: " + menuId));
        existing.setDisplayText(updated.getDisplayText());
        existing.setActive(updated.getActive());
        existing.setSortOrder(updated.getSortOrder());
        ussdMenuRepo.save(existing);
        auditService.log(actorId, "USSD_MENU_UPDATED", "UssdMenu", menuId, null, null);
        return toMenuResponse(existing);
    }

    /* ================================================================== */
    /*  Internal helpers                                                   */
    /* ================================================================== */
    private String buildRootMenu() {
        List<UssdMenu> roots = ussdMenuRepo.findByParentMenuKeyIsNullAndActiveTrueOrderBySortOrderAsc();
        StringBuilder sb = new StringBuilder("CON Welcome to Sheba Ledger\n");
        for (UssdMenu m : roots) {
            sb.append(m.getMenuCode()).append(". ").append(m.getDisplayText()).append("\n");
        }
        return sb.toString().trim();
    }

    private String handleMainMenuSelection(String input) {
        return switch (input) {
            case "1" -> buildSubMenu("CHECK_BALANCE", "CON Check Balance\n1. Share Balance\n2. Loan Balance\n3. Total Savings");
            case "2" -> buildSubMenu("LOAN_STATUS", "CON Loan Status\n1. Current Loan\n2. Repayment Schedule");
            case "3" -> "END Your group's next meeting reminder has been noted.\nDial *384*12345# for more.";
            case "0" -> "END Thank you for using Sheba Ledger. Goodbye!";
            default -> "END Invalid selection. Please try again.";
        };
    }

    private String handleSubMenuSelection(String menu, String sub, Member member) {
        if ("1".equals(menu)) {
            // Balance menu
            if (member == null) return "END Phone number not registered. Please contact your group secretary.";
            return switch (sub) {
                case "1" -> "END Share Balance: " + member.getTotalShares() + " shares";
                case "2" -> "END Loan Balance: Coming soon. Visit your secretary.";
                case "3" -> "END Total Savings: " + member.getTotalSavings() + " ETB";
                default -> "END Invalid selection.";
            };
        }
        return "END Invalid selection.";
    }

    private String buildSubMenu(String key, String defaultText) {
        List<UssdMenu> subs = ussdMenuRepo.findByParentMenuKeyAndActiveTrue(key);
        if (subs.isEmpty()) return defaultText;
        StringBuilder sb = new StringBuilder("CON ");
        for (UssdMenu m : subs) sb.append(m.getMenuCode()).append(". ").append(m.getDisplayText()).append("\n");
        return sb.toString().trim();
    }

    private String renderTemplate(SmsTemplate t, Map<String, String> vars) {
        String body = t.getBody();
        if (vars != null) {
            for (Map.Entry<String, String> e : vars.entrySet()) {
                body = body.replace("{{" + e.getKey() + "}}", e.getValue());
            }
        }
        return body;
    }

    private String formatMeetingDateTime(Instant scheduledAt) {
        if (scheduledAt == null) {
            return "the scheduled time";
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a", Locale.ENGLISH)
                .withZone(ZoneId.systemDefault());
        return formatter.format(scheduledAt);
    }

    private SmsTemplate resolveTemplate(UUID templateId) {
        SmsTemplate template = templateRepo.findById(templateId).orElseThrow(() -> new NoSuchElementException("Template not found: " + templateId));
        if (!Boolean.TRUE.equals(template.getActive())) {
            throw new IllegalStateException("Template is inactive: " + templateId);
        }
        return template;
    }

    private Map<String, Object> buildRequestSnapshot(SendSmsRequest req, String renderedMessage, String templateName, String templateType) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("phoneNumbers", req.getPhoneNumbers());
        snapshot.put("message", req.getMessage());
        snapshot.put("renderedMessage", renderedMessage);
        snapshot.put("templateId", req.getTemplateId());
        snapshot.put("templateName", templateName);
        snapshot.put("templateType", templateType);
        snapshot.put("templateVariables", req.getTemplateVariables());
        return snapshot;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return value == null ? null : String.valueOf(value);
        }
    }

    private SmsTemplate.TemplateType parseTemplateType(String rawType) {
        if (rawType == null || rawType.isBlank()) {
            throw new IllegalArgumentException("Template type is required");
        }

        String normalized = rawType.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if ("TEXT".equals(normalized)) {
            return SmsTemplate.TemplateType.CUSTOM;
        }

        try {
            return SmsTemplate.TemplateType.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid template type: " + rawType + ". Use a valid enum value or 'text'.");
        }
    }

    private SmsTemplateResponse toTemplateResponse(SmsTemplate t) {
        return SmsTemplateResponse.builder().id(t.getId()).templateName(t.getTemplateName()).type(t.getType().name()).body(t.getBody()).description(t.getDescription()).active(t.getActive()).createdAt(t.getCreatedAt()).build();
    }

    private SmsTemplateResponse setTemplateActiveState(UUID templateId, boolean active, String actorId, String auditAction) {
        SmsTemplate template = templateRepo.findById(templateId).orElseThrow(() -> new NoSuchElementException("Template not found: " + templateId));
        if (Boolean.valueOf(active).equals(template.getActive())) {
            return toTemplateResponse(template);
        }

        template.setActive(active);
        template = templateRepo.save(template);
        auditService.log(actorId, auditAction, "SmsTemplate", templateId, null, active ? "ACTIVE" : "INACTIVE");
        return toTemplateResponse(template);
    }

    static String normalizeAfricasTalkingHostOverride(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String trimmed = value.trim();
        try {
            URI uri = URI.create(trimmed);
            if (uri.getHost() != null) {
                String host = uri.getHost();
                return uri.getPort() > 0 ? host + ":" + uri.getPort() : host;
            }
        } catch (IllegalArgumentException ignored) {
            // Fall through to the fallback normalization below.
        }

        return trimmed
                .replaceFirst("^https?://", "")
                .replaceFirst("/+$", "")
                .replaceFirst("/.*$", "");
    }

    @Transactional
    protected void ensureRequiredDefaultSmsTemplates() {
        for (DefaultSmsTemplate required : REQUIRED_DEFAULT_SMS_TEMPLATES) {
            List<SmsTemplate> templatesByType = templateRepo.findByType(required.type());
            if (templatesByType.isEmpty()) {
                saveRequiredTemplate(required);
                continue;
            }

            SmsTemplate template = templatesByType.get(0);
            boolean changed = false;
            if (!Objects.equals(template.getDescription(), required.description())) {
                template.setDescription(required.description());
                changed = true;
            }
            if (!Objects.equals(template.getBody(), required.body())) {
                template.setBody(required.body());
                changed = true;
            }
            if (changed) {
                templateRepo.save(template);
            }
        }
    }

    private void saveRequiredTemplate(DefaultSmsTemplate required) {
        try {
            SmsTemplate template = SmsTemplate.builder()
                    .templateName(required.templateName())
                    .type(required.type())
                    .body(required.body())
                    .description(required.description())
                    .active(true)
                    .build();
            templateRepo.save(template);
        } catch (DataIntegrityViolationException ex) {
            // Another request may have created the same template concurrently.
            log.debug("Default SMS template already exists: {}", required.templateName());
        }
    }

    private record DefaultSmsTemplate(
            String templateName,
            SmsTemplate.TemplateType type,
            String body,
            String description
    ) {
    }

    private UssdMenuResponse toMenuResponse(UssdMenu m) {
        return UssdMenuResponse.builder().id(m.getId()).menuKey(m.getMenuKey()).menuCode(m.getMenuCode()).displayText(m.getDisplayText()).active(m.getActive()).sortOrder(m.getSortOrder()).parentMenuKey(m.getParentMenuKey()).build();
    }

}
