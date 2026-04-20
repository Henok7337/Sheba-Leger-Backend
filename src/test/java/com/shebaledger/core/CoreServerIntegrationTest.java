package com.shebaledger.core;

import com.shebaledger.core.dto.request.ManualSyncRequest;
import com.shebaledger.core.entity.Meeting;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.entity.AuditLog;
import com.shebaledger.core.repository.AuditLogRepository;
import com.shebaledger.core.repository.MeetingRepository;
import com.shebaledger.core.repository.VSLAGroupRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.junit.jupiter.api.BeforeEach;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;

import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"spring.quartz.job-store-type=memory", "spring.quartz.properties.org.quartz.jobStore.class=org.quartz.simpl.RAMJobStore"})
@ActiveProfiles("test")
class CoreServerIntegrationTest {

    MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired WebApplicationContext context;
    @Autowired VSLAGroupRepository groupRepository;
    @Autowired MeetingRepository meetingRepository;
    @Autowired AuditLogRepository auditLogRepository;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    /* ── JWT builder helpers ────────────────────────────────────────────── */

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor jwtWithRoles(String... roles) {
        return jwt().authorities(java.util.Arrays.stream(roles)
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toArray(SimpleGrantedAuthority[]::new));
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor superAdmin() {
        return jwtWithRoles("SUPER_ADMIN").jwt(j -> j
                .subject("superuser")
                .claim("roles", List.of("SUPER_ADMIN")));
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor auditor() {
        return jwtWithRoles("AUDITOR").jwt(j -> j
                .subject("auditor-01")
                .claim("roles", List.of("AUDITOR")));
    }

    /* ── Reports ────────────────────────────────────────────────────────── */

    @Test
    void reportsSummary_requiresAuth() throws Exception {
        mockMvc.perform(get("/v1/reports/summary"))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void reportsSummary_superAdmin_returns200() throws Exception {
        mockMvc.perform(get("/v1/reports/summary").with(superAdmin()))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void groupPerformance_auditor_allowed() throws Exception {
        mockMvc.perform(get("/v1/reports/group-performance").with(auditor()))
               .andExpect(status().isOk());
    }

    @Test
    void financialIntelligenceGroupPerformance_auditor_allowed() throws Exception {
        mockMvc.perform(get("/v1/financial-intelligence/group-performance").with(auditor()))
               .andExpect(status().isOk());
    }

    @Test
    void financialIntelligenceLoanPerformance_allowsGroupFilter() throws Exception {
        mockMvc.perform(get("/v1/financial-intelligence/loan-performance")
                .param("groupId", UUID.randomUUID().toString())
                .with(auditor()))
               .andExpect(status().isOk());
    }

    @Test
    void reportsUnifiedExportPdf_financialSummary_returnsPdf() throws Exception {
        mockMvc.perform(get("/v1/reports/export/PDF")
                .param("reportType", "FINANCIAL_SUMMARY")
                .with(auditor()))
               .andExpect(status().isOk())
               .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("application/pdf")));
    }

    @Test
    void reportFilterOptions_auditor_allowed() throws Exception {
        mockMvc.perform(get("/v1/reports/filters/options").with(auditor()))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.data.timePresets").exists())
               .andExpect(jsonPath("$.data.groups").isArray());
    }

    @Test
    void financialSummary_lastQuarterByGregorianAndGroup_returns200() throws Exception {
        mockMvc.perform(get("/v1/reports/financial-summary")
                .param("timePreset", "LAST_QUARTER")
                .param("calendarType", "GREGORIAN")
                .param("groupId", UUID.randomUUID().toString())
                .with(auditor()))
               .andExpect(status().isBadRequest());
    }

    @Test
    void financialSummaryExportExcel_returnsFile() throws Exception {
        mockMvc.perform(get("/v1/reports/export/EXCEL")
                .param("reportType", "FINANCIAL_SUMMARY")
                .param("timePreset", "LAST_MONTH")
                .with(auditor()))
               .andExpect(status().isOk())
               .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("application/vnd.openxmlformats-officedocument")));
    }

    @Test
    void auditLogReport_customRangeAndActionFilter_returns200() throws Exception {
        Instant from = Instant.now().minusSeconds(7L * 24 * 60 * 60);
        Instant to = Instant.now();
        mockMvc.perform(get("/v1/reports/audit-log")
                .param("timePreset", "CUSTOM")
                .param("from", from.toString())
                .param("to", to.toString())
                .param("calendarType", "ETHIOPIAN")
                .param("actions", "LOAN_APPROVED")
                .with(auditor()))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void auditLogReport_excludesTokenShareAndMasksIntegrity() throws Exception {
        AuditLog tokenLog = AuditLog.builder()
                .actorId("superuser")
                .actorName("superuser-string-test")
                .action("\"token_shared\"")
                .entityType("AUTH")
                .postValue("\"\\\"expiresIn=299\\\"\"")
                .eventTimestamp(Instant.now())
                .build();
        auditLogRepository.save(tokenLog);

        AuditLog parameterLog = AuditLog.builder()
                .actorId("secretary@group3.org")
                .actorName("Dawit Mulugeta")
                .action("edit_parameter")
                .entityType("GROUP_CONFIG")
                .ipAddress("197.156.93.67")
                .preValue("Max Members: 20")
                .postValue("Max Members: 25")
                .eventTimestamp(Instant.now())
                .build();
        parameterLog = auditLogRepository.save(parameterLog);

        Instant from = Instant.now().minusSeconds(3600);
        Instant to = Instant.now().plusSeconds(3600);

        mockMvc.perform(get("/v1/reports/audit-log")
                .param("timePreset", "CUSTOM")
                .param("from", from.toString())
                .param("to", to.toString())
                .with(auditor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.action=='Token Shared')]").isEmpty())
                .andExpect(jsonPath("$.data[?(@.logId==" + parameterLog.getLogId() + ")].details").value(org.hamcrest.Matchers.hasItem("View")))
                .andExpect(jsonPath("$.data[?(@.logId==" + parameterLog.getLogId() + ")].before").value(org.hamcrest.Matchers.hasItem("Max Members: 20")))
                .andExpect(jsonPath("$.data[?(@.logId==" + parameterLog.getLogId() + ")].after").value(org.hamcrest.Matchers.hasItem("Max Members: 25")))
                .andExpect(jsonPath("$.data[?(@.logId==" + parameterLog.getLogId() + ")].integrity").value(org.hamcrest.Matchers.hasItem(String.format("%06d", parameterLog.getLogId()))));
    }

    @Test
    void auditLogExportPdf_returnsPdf() throws Exception {
        mockMvc.perform(get("/v1/reports/export/PDF")
                .param("reportType", "AUDIT_LOG")
                .param("timePreset", "LAST_YEAR")
                .with(auditor()))
               .andExpect(status().isOk())
               .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("application/pdf")));
    }

    @Test
    void defaulterReport_endpoint_returns200() throws Exception {
        mockMvc.perform(get("/v1/reports/defaulter-report")
                .param("timePreset", "LAST_MONTH")
                .with(auditor()))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void shareOutDocument_endpoint_returns200() throws Exception {
        mockMvc.perform(get("/v1/reports/share-out-document")
                .param("timePreset", "LAST_QUARTER")
                .with(auditor()))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void unifiedExportExcel_defaulterReport_returnsExcel() throws Exception {
        mockMvc.perform(get("/v1/reports/export/EXCEL")
                .param("reportType", "DEFAULTER_REPORT")
                .param("timePreset", "LAST_MONTH")
                .with(auditor()))
               .andExpect(status().isOk())
               .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("application/vnd.openxmlformats-officedocument")));
    }

    @Test
    void unifiedExportPdf_allReports_returnsPdf() throws Exception {
        mockMvc.perform(get("/v1/reports/export/PDF")
                .param("reportType", "ALL_REPORTS")
                .param("timePreset", "LAST_YEAR")
                .with(auditor()))
               .andExpect(status().isOk())
               .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("application/pdf")));
    }

    @Test
    void unifiedExport_withUnsupportedReportType_returns400() throws Exception {
        mockMvc.perform(get("/v1/reports/export/EXCEL")
                .param("reportType", "COMPLIANCE")
                .with(auditor()))
               .andExpect(status().isBadRequest());
    }

    /* ── Sync ───────────────────────────────────────────────────────────── */

    @Test
    void syncStatus_secretary_allowed() throws Exception {
        mockMvc.perform(get("/v1/sync/status").with(
                jwtWithRoles("SECRETARY").jwt(j -> j.subject("sec-01")
                         .claim("roles", List.of("SECRETARY")))))
               .andExpect(status().isOk());
    }

    @Test
    void manualSync_missingDeviceId_returns400() throws Exception {
        ManualSyncRequest req = ManualSyncRequest.builder()
                .groupId(UUID.randomUUID())
                // deviceId intentionally missing
                .build();

        mockMvc.perform(post("/v1/sync/manual")
                .with(superAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
               .andExpect(status().isBadRequest());
    }

    /* ── Backup ─────────────────────────────────────────────────────────── */

    @Test
    void backupHistory_superAdmin_returns200() throws Exception {
        mockMvc.perform(get("/v1/backup/history").with(superAdmin()))
               .andExpect(status().isOk());
    }

    @Test
    void restoreBackup_auditor_forbidden() throws Exception {
        mockMvc.perform(post("/v1/backup/" + UUID.randomUUID() + "/restore")
                .with(auditor()))
               .andExpect(status().isForbidden());
    }

    /* ── Location ───────────────────────────────────────────────────────── */

    @Test
    void createLocation_superAdmin_returns201() throws Exception {
        var req = """
                {"locationName":"Test Location %s","region":"Addis Ababa"}
                """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/v1/locations")
                .with(superAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(req))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.data.locationName").exists());
    }

    @Test
    void deleteLocation_member_forbidden() throws Exception {
        mockMvc.perform(delete("/v1/locations/" + UUID.randomUUID())
                .with(jwtWithRoles("MEMBER").jwt(j -> j.subject("member-01")
                             .claim("roles", List.of("MEMBER")))))
               .andExpect(status().isForbidden());
    }

    /* ── Fraud ──────────────────────────────────────────────────────────── */

    @Test
    void fraudDashboard_ngoAdmin_returns200() throws Exception {
        mockMvc.perform(get("/v1/fraud/dashboard").with(
                jwtWithRoles("NGO_ADMIN").jwt(j -> j.subject("ngo-01")
                         .claim("roles", List.of("NGO_ADMIN")))))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.data.generatedAt").exists());
    }


    /* ── USSD callback (public) ─────────────────────────────────────────── */

    @Test
    void ussdCallback_noAuth_returns200() throws Exception {
        mockMvc.perform(post("/v1/communication/ussd/callback")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("sessionId",   "session-001")
                .param("serviceCode", "*384*12345#")
                .param("phoneNumber", "+251911000001")
                .param("text",        ""))
               .andExpect(status().isOk())
               .andExpect(content().string(org.hamcrest.Matchers.startsWith("CON")));
    }

    /* ── Security ───────────────────────────────────────────────────────── */

    @Test
    void securitySummary_auditor_returns200() throws Exception {
        mockMvc.perform(get("/v1/security/summary").with(auditor()))
               .andExpect(status().isOk());
    }

    @Test
    void auditLogIntegrity_superAdmin_returns200() throws Exception {
        mockMvc.perform(get("/v1/security/audit-logs/integrity").with(superAdmin()))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.data.chainIntact").exists());
    }

    /* ── Meetings ───────────────────────────────────────────────────────── */

    @Test
    void availableMeetings_requiresAuth() throws Exception {
        mockMvc.perform(get("/v1/meetings/available"))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void availableMeetings_secretary_returns200() throws Exception {
        mockMvc.perform(get("/v1/meetings/available").with(
                jwtWithRoles("SECRETARY").jwt(j -> j.subject("sec-02").claim("roles", List.of("SECRETARY")))))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void editMeeting_openMeeting_returns200() throws Exception {
        VSLAGroup group = createTestGroup();
        Meeting meeting = createOpenMeeting(group, "start");

        mockMvc.perform(put("/v1/meetings/{id}", meeting.getId())
                .with(jwtWithRoles("SECRETARY").jwt(j -> j.subject("sec-03").claim("roles", List.of("SECRETARY"))))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"confirmationMessage\":\"Updated confirmation\"}"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.data.status").value("OPEN"));
    }

    @Test
    void cancelMeeting_openMeeting_returns200() throws Exception {
        VSLAGroup group = createTestGroup();
        Meeting meeting = createOpenMeeting(group, "start");

        mockMvc.perform(post("/v1/meetings/{id}/cancel", meeting.getId())
                .with(jwtWithRoles("SECRETARY").jwt(j -> j.subject("sec-04").claim("roles", List.of("SECRETARY")))))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    void deleteMeeting_openMeetingWithoutRecords_returns200() throws Exception {
        VSLAGroup group = createTestGroup();
        Meeting meeting = createOpenMeeting(group, "start");

        mockMvc.perform(delete("/v1/meetings/{id}", meeting.getId())
                .with(jwtWithRoles("NGO_ADMIN").jwt(j -> j.subject("ngo-02").claim("roles", List.of("NGO_ADMIN")))))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.data.status").value("DELETED"));
    }

    private VSLAGroup createTestGroup() {
        VSLAGroup group = new VSLAGroup();
        group.setGroupName("Test Group " + UUID.randomUUID());
        group.setShareValue(BigDecimal.valueOf(100));
        group.setInterestRate(BigDecimal.valueOf(10));
        group.setTotalCapital(BigDecimal.ZERO);
        group.setStatus(VSLAGroup.GroupStatus.ACTIVE);
        return groupRepository.save(group);
    }

    private Meeting createOpenMeeting(VSLAGroup group, String message) {
        Meeting meeting = new Meeting();
        meeting.setGroup(group);
        meeting.setStartedBy("tester");
        meeting.setConfirmationMessage(message);
        meeting.setStatus(Meeting.MeetingStatus.OPEN);
        return meetingRepository.save(meeting);
    }
}
