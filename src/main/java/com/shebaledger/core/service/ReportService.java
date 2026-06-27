package com.shebaledger.core.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.shebaledger.core.dto.response.*;
import com.shebaledger.core.entity.AuditLog;
import com.shebaledger.core.entity.Loan;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.repository.*;
import com.shebaledger.core.security.IdentityServerClient;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Generates all report types:
 * <ul>
 *   <li>Group performance (savings rate, attendance, loan utilisation)</li>
 *   <li>Loan performance  (repayment rate, default rate, outstanding)</li>
 *   <li>Member insights   (top savers, defaulters, consistency ranking)</li>
 *   <li>Compliance reports (NBE-style audit-ready PDF/Excel)</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {
    private final VSLAGroupRepository groupRepo;
    private final MemberRepository memberRepo;
    private final LoanRepository loanRepo;
    private final TransactionRepository txRepo;
    private final AuditLogRepository auditRepo;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final IdentityServerClient identityClient;

    @Value("${reports.export.temp-dir}")
    private String tempDir;

    @Value("${identity-server.default-tenant-id:#{null}}")
    private UUID defaultTenantId;

    public enum FinancialIntelligenceReportType {
        GROUP_PERFORMANCE,
        LOAN_PERFORMANCE,
        MEMBER_INSIGHTS
    }

    public enum TimePreset {
        LAST_DAY,
        LAST_WEEK,
        LAST_MONTH,
        LAST_QUARTER,
        LAST_YEAR,
        CUSTOM
    }

    public enum CalendarType {
        GREGORIAN,
        ETHIOPIAN
    }

    public enum ExportFormat {
        EXCEL,
        PDF
    }

    public enum ExportReportType {
        FINANCIAL_SUMMARY,
        AUDIT_LOG,
        DEFAULTER_REPORT,
        SHARE_OUT_DOCUMENT,
        ALL_REPORTS
    }

    private record ReportWindow(Instant from, Instant to, CalendarType calendarType, UUID groupId) {}

    private record TransactionBreakdownRow(String transactionType, long count, BigDecimal totalAmount) {}

    private record DefaulterRow(String memberName,
                                String loanId,
                                BigDecimal outstanding,
                                int missedPayments,
                                long daysOverdue,
                                BigDecimal totalDefaultedAmount) {}

    private record ShareOutRow(String memberName,
                               BigDecimal shares,
                               BigDecimal savings,
                               BigDecimal loans,
                               BigDecimal finalPayOut) {}

    private static final String UNASSIGNED_REGION = "UNASSIGNED";

    /* ------------------------------------------------------------------ */
    /*  All Reports Summary                                                 */
    /* ------------------------------------------------------------------ */
    @Cacheable(value = "reports", key = "'all_summary'")
    public AllReportsSummaryResponse getAllReportsSummary() {
        long totalGroups = groupRepo.count();
        long activeGroups = groupRepo.countByStatus(VSLAGroup.GroupStatus.ACTIVE);
        long totalLoans = loanRepo.count();
        long overdueLoans = loanRepo.findByStatus(Loan.LoanStatus.OVERDUE).size();
        BigDecimal capital = groupRepo.sumTotalCapitalActive();

        return AllReportsSummaryResponse.builder()
                .totalGroups(totalGroups)
                .activeGroups(activeGroups)
                .totalLoans(totalLoans)
                .overdueLoans(overdueLoans)
                .totalCapitalETB(capital != null ? capital : BigDecimal.ZERO)
                .generatedAt(Instant.now())
                .build();
    }

            /* ------------------------------------------------------------------ */
            /*  Ledger Summary                                                     */
            /* ------------------------------------------------------------------ */
            public LedgerSummaryResponse getLedgerSummary() {
            long totalGroups = groupRepo.count();
            long activeGroups = groupRepo.countByStatus(VSLAGroup.GroupStatus.ACTIVE);
            BigDecimal totalCapital = groupRepo.sumTotalCapitalAll();
            BigDecimal outstandingLoans = loanRepo.findByStatus(Loan.LoanStatus.ACTIVE).stream()
                .map(loan -> safeOutstandingBalance(loan.getPrincipal(), loan.getAmountRepaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(loanRepo.findByStatus(Loan.LoanStatus.OVERDUE).stream()
                    .map(loan -> safeOutstandingBalance(loan.getPrincipal(), loan.getAmountRepaid()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            long defaulters = loanRepo.findByStatus(Loan.LoanStatus.DEFAULTED).size();

            return new LedgerSummaryResponse(
                totalGroups,
                activeGroups,
                totalCapital != null ? totalCapital : BigDecimal.ZERO,
                outstandingLoans,
                defaulters,
                Instant.now()
            );
            }

    /* ------------------------------------------------------------------ */
    /*  Group Performance                                                   */
    /* ------------------------------------------------------------------ */
    @Cacheable(value = "reports", key = "#locationId != null ? #locationId : 'all_locations'")
    public List<GroupPerformanceResponse> getGroupPerformance(UUID locationId) {
        return getGroupPerformance(locationId, null);
    }

    public List<GroupPerformanceResponse> getGroupPerformance(UUID locationId, UUID groupId) {
        if (locationId != null && groupId != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use either locationId or groupId filter, not both");
        }

        List<VSLAGroup> groups = locationId != null ? groupRepo.findByLocationId(locationId) : groupRepo.findAll();
        if (groupId != null) {
            groups = groups.stream().filter(g -> g.getId().equals(groupId)).toList();
        }

        return groups.stream().map(g -> {
            long memberCount = memberRepo.countByGroup_Id(g.getId());
            long activeLoans = loanRepo.countActiveByGroup(g.getId());
            BigDecimal outstanding = loanRepo.sumOutstandingByGroup(g.getId());
            Double avgConsistency = memberRepo.avgConsistencyScore(g.getId());
            Double avgRisk = loanRepo.avgRiskScoreByGroup(g.getId());

            return GroupPerformanceResponse.builder()
                    .groupId(g.getId())
                    .groupName(g.getGroupName())
                    .status(g.getStatus().name())
                    .totalCapital(g.getTotalCapital())
                    .memberCount(memberCount)
                    .activeLoans(activeLoans)
                    .outstandingLoanBalance(outstanding != null ? outstanding : BigDecimal.ZERO)
                    .averageConsistencyScore(avgConsistency != null ? avgConsistency : 0.0)
                    .averageLoanRiskScore(avgRisk != null ? avgRisk : 0.0)
                    .shareValue(g.getShareValue())
                    .interestRate(g.getInterestRate())
                    .locationName(g.getLocation() != null ? g.getLocation().getRegion() : null)
                    .build();
        }).collect(Collectors.toList());
    }

    private BigDecimal safeOutstandingBalance(BigDecimal principal, BigDecimal repaid) {
        BigDecimal safePrincipal = principal != null ? principal : BigDecimal.ZERO;
        BigDecimal safeRepaid = repaid != null ? repaid : BigDecimal.ZERO;
        return safePrincipal.subtract(safeRepaid).max(BigDecimal.ZERO);
    }

        /* ------------------------------------------------------------------ */
        /*  Regional Distribution                                              */
        /* ------------------------------------------------------------------ */
        @Cacheable(value = "reports", key = "#region != null ? 'regional_' + #region : 'regional_all'")
        public List<RegionalDistributionResponse> getRegionalDistribution(String region) {
        String normalizedRegion = region != null ? region.trim() : null;
        if (normalizedRegion != null && normalizedRegion.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'region' must not be blank");
        }

        List<VSLAGroup> groups = groupRepo.findAllWithLocation();
        BigDecimal overallCapital = groups.stream()
            .map(group -> safeCapital(group.getTotalCapital()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, List<VSLAGroup>> groupsByRegion = groups.stream()
            .collect(Collectors.groupingBy(this::resolveRegionName, LinkedHashMap::new, Collectors.toList()));

        return groupsByRegion.entrySet().stream()
            .filter(entry -> normalizedRegion == null || entry.getKey().equalsIgnoreCase(normalizedRegion))
            .map(entry -> {
                BigDecimal regionCapital = entry.getValue().stream()
                    .map(group -> safeCapital(group.getTotalCapital()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal capitalPercentage = overallCapital.signum() == 0
                    ? BigDecimal.ZERO
                    : regionCapital.multiply(BigDecimal.valueOf(100))
                    .divide(overallCapital, 2, RoundingMode.HALF_UP);

                return new RegionalDistributionResponse(
                    entry.getKey(),
                    entry.getValue().size(),
                    regionCapital,
                    capitalPercentage
                );
            })
            .sorted(Comparator.comparing(RegionalDistributionResponse::totalCapital, Comparator.reverseOrder())
                .thenComparing(RegionalDistributionResponse::region, String.CASE_INSENSITIVE_ORDER))
            .toList();
        }

    /* ------------------------------------------------------------------ */
    /*  Loan Performance                                                    */
    /* ------------------------------------------------------------------ */
    public LoanPerformanceResponse getLoanPerformance(UUID groupId, Instant from, Instant to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'from' must be before 'to'");
        }

        List<Loan> loans = groupId != null ? loanRepo.findByGroupId(groupId) : loanRepo.findAll();
        if (from != null) {
            loans = loans.stream().filter(l -> l.getCreatedAt() != null && !l.getCreatedAt().isBefore(from)).toList();
        }
        if (to != null) {
            loans = loans.stream().filter(l -> l.getCreatedAt() != null && !l.getCreatedAt().isAfter(to)).toList();
        }

        long total = loans.size();
        long active = loans.stream().filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE).count();
        long paid = loans.stream().filter(l -> l.getStatus() == Loan.LoanStatus.PAID).count();
        long overdue = loans.stream().filter(l -> l.getStatus() == Loan.LoanStatus.OVERDUE).count();
        long defaulted = loans.stream().filter(l -> l.getStatus() == Loan.LoanStatus.DEFAULTED).count();

        BigDecimal totalDisbursed = loans.stream().map(Loan::getPrincipal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRepaid = loans.stream().map(Loan::getAmountRepaid).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = loans.stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE || l.getStatus() == Loan.LoanStatus.OVERDUE)
                .map(l -> l.getPrincipal().subtract(l.getAmountRepaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double repaymentRate = total > 0
                ? BigDecimal.valueOf((double) paid / total * 100).setScale(2, RoundingMode.HALF_EVEN).doubleValue()
                : 0.0;
        double defaultRate = total > 0
                ? BigDecimal.valueOf((double) defaulted / total * 100).setScale(2, RoundingMode.HALF_EVEN).doubleValue()
                : 0.0;

        return LoanPerformanceResponse.builder()
                .totalLoans(total)
                .activeLoans(active)
                .paidLoans(paid)
                .overdueLoans(overdue)
                .defaultedLoans(defaulted)
                .totalDisbursedETB(totalDisbursed)
                .totalRepaidETB(totalRepaid)
                .outstandingBalanceETB(outstanding)
                .repaymentRatePct(repaymentRate)
                .defaultRatePct(defaultRate)
                .generatedAt(Instant.now())
                .build();
    }

    private String resolveRegionName(VSLAGroup group) {
        if (group.getLocation() == null || group.getLocation().getRegion() == null || group.getLocation().getRegion().isBlank()) {
            return UNASSIGNED_REGION;
        }
        return group.getLocation().getRegion().trim();
    }

    private BigDecimal safeCapital(BigDecimal capital) {
        return capital != null ? capital : BigDecimal.ZERO;
    }

    /* ------------------------------------------------------------------ */
    /*  Member Insights                                                     */
    /* ------------------------------------------------------------------ */
    public MemberInsightsResponse getMemberInsights(UUID groupId) {
        List<Member> members = groupId != null ? memberRepo.findByGroup_Id(groupId) : memberRepo.findAll();

        // Fetch all scoring records from identity server and index by userId
        List<Map<String, Object>> rawScores = identityClient.fetchAllScoringData();
        Map<String, Map<String, Object>> scoreByUserId = rawScores.stream()
                .filter(s -> s.get("userId") != null)
                .collect(Collectors.toMap(
                        s -> s.get("userId").toString(),
                        s -> s,
                        (a, b) -> a
                ));

        // Optionally enrich with tenant user list to validate membership
        UUID tenantId = defaultTenantId;
        if (tenantId == null && groupId != null) {
            // Try to derive tenant from the group's identity-server tenant via its UUID
            tenantId = groupId;
        }
        Map<String, Map<String, Object>> tenantUserById = new HashMap<>();
        if (tenantId != null) {
            List<Map<String, Object>> tenantUsers = identityClient.fetchTenantUsersByPath(tenantId);
            for (Map<String, Object> u : tenantUsers) {
                Object uid = u.get("id");
                if (uid != null) tenantUserById.put(uid.toString(), u);
            }
        }

        List<MemberInsightsResponse.MemberStat> stats = members.stream().map(m -> {
            BigDecimal savings = txRepo.sumSavingsByMember(m.getId());
            List<Loan> activeLoans = loanRepo.findByMember_Id(m.getId())
                    .stream()
                    .filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE)
                    .toList();

            // Look up scoring data for this member via their identity server userId
            String identityId = m.getIdentityUserId();
            Map<String, Object> score = identityId != null
                    ? scoreByUserId.getOrDefault(identityId, Map.of())
                    : Map.of();

            int creditScore = score.get("currentScore") instanceof Number n
                    ? n.intValue() : m.getConsistencyScore();
            String riskLevel = score.get("riskLevel") instanceof String r ? r : "UNKNOWN";
            double attendanceRate = score.get("attendanceFactor") instanceof Number n
                    ? Math.round(n.doubleValue() * 100.0 * 10) / 10.0 : 0.0;
            double repaymentRate = score.get("repaymentFactor") instanceof Number n
                    ? Math.round(n.doubleValue() * 100.0 * 10) / 10.0 : 0.0;
            double savingsFactor = score.get("savingsFactor") instanceof Number n
                    ? n.doubleValue() : 0.0;

            MemberInsightsResponse.MemberStat stat = MemberInsightsResponse.MemberStat.builder()
                    .memberId(m.getId())
                    .fullName(m.getFullName())
                    .phoneNumber(m.getPhoneNumber())
                    .consistencyScore(creditScore)
                    .totalSavings(savings != null ? savings : BigDecimal.ZERO)
                    .totalShares(m.getTotalShares())
                    .activeLoans(activeLoans.size())
                    .status(m.getStatus().name())
                    .build();

            stat.setCreditScore(creditScore);
            stat.setRiskLevel(riskLevel);
            stat.setAttendanceRate(attendanceRate);
            stat.setRepaymentRate(repaymentRate);
            stat.setSavingsFactor(savingsFactor);

            return stat;
        }).sorted(Comparator.comparingInt(MemberInsightsResponse.MemberStat::getConsistencyScore).reversed()).toList();

        double avgScore = stats.stream().mapToInt(MemberInsightsResponse.MemberStat::getConsistencyScore).average().orElse(0);
        return MemberInsightsResponse.builder()
                .members(stats)
                .averageConsistencyScore(avgScore)
                .totalMembers(stats.size())
                .generatedAt(Instant.now())
                .build();
    }

    /* ------------------------------------------------------------------ */
    /*  Compliance Report                                                   */
    /* ------------------------------------------------------------------ */
    public ComplianceReportResponse getComplianceReport(Instant from, Instant to) {
        Instant start = from != null ? from : Instant.now().minus(365, ChronoUnit.DAYS);
        Instant end = to != null ? to : Instant.now();

        List<Transaction> txs = txRepo.findByDateRange(start, end);

        BigDecimal totalSavings = txs.stream()
                .filter(t -> t.getType() == Transaction.TransactionType.SAVING)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRepayments = txs.stream()
                .filter(t -> t.getType() == Transaction.TransactionType.REPAYMENT)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Loan> defaultedLoans = loanRepo.findByStatus(Loan.LoanStatus.DEFAULTED);

        return ComplianceReportResponse.builder()
                .periodFrom(start)
                .periodTo(end)
                .totalTransactions(txs.size())
                .totalSavingsCollectedETB(totalSavings)
                .totalRepaymentsReceivedETB(totalRepayments)
                .defaultedLoanCount(defaultedLoans.size())
                .activeGroupCount(groupRepo.countByStatus(VSLAGroup.GroupStatus.ACTIVE))
                .auditLogEntries(auditRepo.count())
                .nbeCompliant(defaultedLoans.isEmpty())
                .generatedAt(Instant.now())
                .build();
    }

    /* ------------------------------------------------------------------ */
    /*  Excel Export                                                        */
    /* ------------------------------------------------------------------ */
    public File exportGroupPerformanceExcel(UUID locationId) throws IOException {
        List<GroupPerformanceResponse> data = getGroupPerformance(locationId, null);
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Group Performance");
            String[] headers = {
                    "Group ID", "Group Name", "Status", "Total Capital (ETB)", "Members", "Active Loans",
                    "Outstanding Balance", "Avg Consistency", "Share Value", "Interest Rate", "Location"
            };

            // Header row
            Row headerRow = sheet.createRow(0);
            CellStyle boldStyle = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            boldStyle.setFont(font);

            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(boldStyle);
            }

            // Data rows
            int rowNum = 1;
            for (GroupPerformanceResponse r : data) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(r.getGroupId().toString());
                row.createCell(1).setCellValue(r.getGroupName());
                row.createCell(2).setCellValue(r.getStatus());
                row.createCell(3).setCellValue(r.getTotalCapital().doubleValue());
                row.createCell(4).setCellValue(r.getMemberCount());
                row.createCell(5).setCellValue(r.getActiveLoans());
                row.createCell(6).setCellValue(r.getOutstandingLoanBalance().doubleValue());
                row.createCell(7).setCellValue(r.getAverageConsistencyScore());
                row.createCell(8).setCellValue(r.getShareValue().doubleValue());
                row.createCell(9).setCellValue(r.getInterestRate().doubleValue());
                row.createCell(10).setCellValue(r.getLocationName() != null ? r.getLocationName() : "");
            }
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
            File file = File.createTempFile("group-performance-", ".xlsx", new File(ensureTempDir()));
            try (FileOutputStream fos = new FileOutputStream(file)) {
                wb.write(fos);
            }
            return file;
        }
    }

    public File exportFinancialIntelligencePdf(FinancialIntelligenceReportType reportType, UUID groupId, Instant from, Instant to) throws IOException {
        File file = File.createTempFile("financial-intelligence-", ".pdf", new File(ensureTempDir()));
        try (PdfWriter writer = new PdfWriter(file);
             com.itextpdf.kernel.pdf.PdfDocument pdf = new com.itextpdf.kernel.pdf.PdfDocument(writer);
             Document document = new Document(pdf)) {
            document.add(new Paragraph("Sheba Ledger - Financial Intelligence Report"));
            document.add(new Paragraph("Report: " + reportType.name()));
            document.add(new Paragraph("Generated At: " + Instant.now()));
            if (groupId != null) {
                document.add(new Paragraph("Group Filter: " + groupId));
            }
            document.add(new Paragraph(" "));

            switch (reportType) {
                case GROUP_PERFORMANCE -> writeGroupPerformanceTable(document, groupId);
                case LOAN_PERFORMANCE -> writeLoanPerformanceTable(document, groupId, from, to);
                case MEMBER_INSIGHTS -> writeMemberInsightsTable(document, groupId);
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported report type");
            }
        }
        return file;
    }

    public Map<String, Object> getReportFilterOptions() {
        List<Map<String, Object>> groups = new ArrayList<>();
        groups.add(Map.of("groupId", "ALL", "groupName", "All Groups"));
        for (VSLAGroup group : groupRepo.findAll()) {
            groups.add(Map.of("groupId", group.getId().toString(), "groupName", group.getGroupName()));
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("timePresets", TimePreset.values());
        payload.put("calendarTypes", CalendarType.values());
        payload.put("reportTypes", ExportReportType.values());
        payload.put("auditActions", List.of("LOAN_APPROVED", "LOAN_PENDING", "LOAN_REJECTED", "MEMBER_ADDED", "MEETING_HELD"));
        payload.put("groups", groups);
        return payload;
    }

    public List<DefaulterReportRowResponse> getDefaulterReport(TimePreset timePreset,
                                                               Instant from,
                                                               Instant to,
                                                               CalendarType calendarType,
                                                               UUID groupId) {
        ReportWindow window = resolveWindow(timePreset, from, to, calendarType, groupId);
        return buildDefaulterRows(window).stream()
                .map(row -> new DefaulterReportRowResponse(
                        row.memberName(),
                        row.loanId(),
                        row.outstanding(),
                        row.missedPayments(),
                        row.daysOverdue(),
                        row.totalDefaultedAmount()))
                .toList();
    }

    public List<ShareOutDocumentRowResponse> getShareOutDocumentReport(TimePreset timePreset,
                                                                        Instant from,
                                                                        Instant to,
                                                                        CalendarType calendarType,
                                                                        UUID groupId) {
        ReportWindow window = resolveWindow(timePreset, from, to, calendarType, groupId);
        return buildShareOutRows(window).stream()
                .map(row -> new ShareOutDocumentRowResponse(
                        row.memberName(),
                        row.shares(),
                        row.savings(),
                        row.loans(),
                        row.finalPayOut()))
                .toList();
    }

    public File exportReports(ExportFormat format,
                              String reportType,
                              TimePreset timePreset,
                              Instant from,
                              Instant to,
                              CalendarType calendarType,
                              List<String> actions,
                              UUID groupId,
                              String search,
                              String actionType) throws IOException {
        ReportWindow window = resolveWindow(timePreset, from, to, calendarType, groupId);
        ExportReportType resolvedType = resolveExportReportType(reportType, actions);

        return format == ExportFormat.EXCEL
                ? buildUnifiedExcel(window, resolvedType, actions, search, actionType)
                : buildUnifiedPdf(window, resolvedType, actions, search, actionType);
    }

    public ExportReportType resolveExportReportType(String reportType, List<String> actions) {
        if (reportType == null || reportType.isBlank()) {
            if (actions != null && !actions.isEmpty()) {
                return ExportReportType.AUDIT_LOG;
            }
            return ExportReportType.ALL_REPORTS;
        }

        String normalized = normalizeAction(reportType);
        return switch (normalized) {
            case "FINANCIAL_SUMMARY", "FINANCIAL", "SUMMARY" -> ExportReportType.FINANCIAL_SUMMARY;
            case "AUDIT_LOG", "AUDIT" -> ExportReportType.AUDIT_LOG;
            case "DEFAULTER_REPORT", "DEFAULTERS", "DEFAULTER" -> ExportReportType.DEFAULTER_REPORT;
            case "SHARE_OUT_DOCUMENT", "SHARE_OUT", "SHAREOUT" -> ExportReportType.SHARE_OUT_DOCUMENT;
            case "ALL", "ALL_REPORTS" -> ExportReportType.ALL_REPORTS;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported reportType: " + reportType);
        };
    }

    public Map<String, Object> getFinancialSummary(TimePreset timePreset, Instant from, Instant to, CalendarType calendarType, UUID groupId) {
        ReportWindow window = resolveWindow(timePreset, from, to, calendarType, groupId);
        List<Transaction> transactions = getTransactions(window);
        List<Loan> loans = getLoans(window);

        BigDecimal totalSavings = sumAmount(transactions, Transaction.TransactionType.SAVING);
        BigDecimal totalLoans = loans.stream().map(Loan::getPrincipal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal interestEarned = loans.stream().map(Loan::getInterestAccrued).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = loans.stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE || l.getStatus() == Loan.LoanStatus.OVERDUE)
                .map(l -> l.getPrincipal().subtract(l.getAmountRepaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<TransactionBreakdownRow> breakdown = buildTransactionBreakdown(transactions);
        List<Map<String, Object>> breakdownRows = breakdown.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("transactionType", row.transactionType());
            map.put("count", row.count());
            map.put("totalAmount", row.totalAmount());
            return map;
        }).toList();

        Map<String, Object> filters = new HashMap<>();
        filters.put("timePreset", timePreset != null ? timePreset : TimePreset.LAST_MONTH);
        filters.put("calendarType", window.calendarType());
        filters.put("groupId", window.groupId() != null ? window.groupId() : "ALL");
        filters.put("from", window.from());
        filters.put("to", window.to());

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalSavings", totalSavings);
        summary.put("totalLoans", totalLoans);
        summary.put("interestEarned", interestEarned);
        summary.put("outstanding", outstanding);

        Map<String, Object> result = new HashMap<>();
        result.put("filters", filters);
        result.put("summary", summary);
        result.put("transactionTable", breakdownRows);
        result.put("generatedAt", Instant.now());
        return result;
    }

    public File exportFinancialSummary(ExportFormat format, TimePreset timePreset, Instant from, Instant to, CalendarType calendarType, UUID groupId) throws IOException {
        ReportWindow window = resolveWindow(timePreset, from, to, calendarType, groupId);
        List<Transaction> transactions = getTransactions(window);
        List<Loan> loans = getLoans(window);

        BigDecimal totalSavings = sumAmount(transactions, Transaction.TransactionType.SAVING);
        BigDecimal totalLoans = loans.stream().map(Loan::getPrincipal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal interestEarned = loans.stream().map(Loan::getInterestAccrued).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = loans.stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE || l.getStatus() == Loan.LoanStatus.OVERDUE)
                .map(l -> l.getPrincipal().subtract(l.getAmountRepaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<TransactionBreakdownRow> breakdown = buildTransactionBreakdown(transactions);
        return format == ExportFormat.EXCEL
                ? buildFinancialSummaryExcel(window, totalSavings, totalLoans, interestEarned, outstanding, breakdown)
                : buildFinancialSummaryPdf(window, totalSavings, totalLoans, interestEarned, outstanding, breakdown);
    }

    public List<Map<String, Object>> getAuditLogReport(TimePreset timePreset,
                                                        Instant from,
                                                        Instant to,
                                                        CalendarType calendarType,
                                                        List<String> actions,
                                                        UUID groupId,
                                                        String search,
                                                        String actionType) {
        ReportWindow window = resolveWindow(timePreset, from, to, calendarType, groupId);
        List<String> normalizedActions = normalizeAuditActions(actions);
        List<String> actionFilters;
        if (actionType != null && !actionType.isBlank()) {
            List<String> merged = new ArrayList<>(normalizedActions);
            merged.add(normalizeAction(actionType));
            actionFilters = merged.stream().filter(a -> !a.isBlank()).distinct().toList();
        } else {
            actionFilters = normalizedActions;
        }

        List<AuditLog> logs = auditRepo.findAllByDateRange(window.from(), window.to());
        logs = logs.stream()
                .filter(l -> !"TOKEN_SHARED".equals(normalizeAction(l.getAction())))
                .toList();

        if (!actionFilters.isEmpty()) {
            logs = logs.stream().filter(l -> actionFilters.contains(normalizeAction(l.getAction()))).toList();
        }
        if (window.groupId() != null) {
            String gid = window.groupId().toString();
            logs = logs.stream().filter(l -> matchesGroup(l, gid)).toList();
        }
        if (search != null && !search.isBlank()) {
            String needle = search.trim().toLowerCase(Locale.ROOT);
            logs = logs.stream().filter(l -> matchesSearch(l, needle)).toList();
        }

        // Map core logs and carry a sort key from eventTimestamp
        List<Map<String, Object>> coreRows = logs.stream()
                .map(l -> {
                    Map<String, Object> row = mapAuditLogRow(l);
                    row.put("_ts", l.getEventTimestamp() != null ? l.getEventTimestamp().toString() : "");
                    return row;
                })
                .collect(Collectors.toCollection(ArrayList::new));

        // Fetch identity-server logs and apply the same filters
        List<Map<String, Object>> identityRows = fetchAndMapIdentityLogs(window, actionFilters, search);

        // Merge, sort descending by timestamp, then strip the hidden sort key
        List<Map<String, Object>> merged = new ArrayList<>(coreRows.size() + identityRows.size());
        merged.addAll(coreRows);
        merged.addAll(identityRows);
        merged.sort((a, b) -> {
            String ta = String.valueOf(a.getOrDefault("_ts", ""));
            String tb = String.valueOf(b.getOrDefault("_ts", ""));
            return tb.compareTo(ta);
        });
        merged.forEach(row -> row.remove("_ts"));
        return merged;
    }

    public Map<String, Object> getAuditLogEntryDetail(String logId) {
        if (logId != null && logId.startsWith("IDN-")) {
            String uuid = logId.substring(4);
            Map<String, Object> identityLog = identityClient.fetchIdentityAuditLogById(uuid)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Identity audit log entry not found"));
            return mapIdentityLogDetail(identityLog);
        }

        long numericId;
        try {
            numericId = Long.parseLong(logId);
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid audit log ID: " + logId);
        }

        AuditLog log = auditRepo.findById(numericId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Audit log entry not found"));

        String beforeText = extractChangeText(log.getPreValue());
        String afterText = extractChangeText(log.getPostValue());
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("logId", log.getLogId());
        detail.put("timestamp", toUtcDisplay(log.getEventTimestamp()));
        detail.put("actor", buildActorDisplay(log));
        detail.put("action", toActionDisplay(log.getAction()));
        detail.put("ipAddressOrDeviceId", firstNonNull(normalizeStringValue(log.getIpAddress()), normalizeStringValue(log.getDeviceId()), "N/A"));
        detail.put("before", beforeText);
        detail.put("after", afterText);
        detail.put("integrity", buildIntegrityMask(log.getLogId()));
        detail.put("source", "CORE");
        return detail;
    }

    public File exportAuditLogReport(ExportFormat format,
                                     TimePreset timePreset,
                                     Instant from,
                                     Instant to,
                                     CalendarType calendarType,
                                     List<String> actions,
                                     UUID groupId,
                                     String search,
                                     String actionType) throws IOException {
        ReportWindow window = resolveWindow(timePreset, from, to, calendarType, groupId);
        List<Map<String, Object>> rows = getAuditLogReport(timePreset, from, to, calendarType, actions, groupId, search, actionType);
        return format == ExportFormat.EXCEL ? buildAuditLogExcel(window, rows) : buildAuditLogPdf(window, rows);
    }

    private File buildFinancialSummaryExcel(ReportWindow window,
                                            BigDecimal totalSavings,
                                            BigDecimal totalLoans,
                                            BigDecimal interestEarned,
                                            BigDecimal outstanding,
                                            List<TransactionBreakdownRow> breakdown) throws IOException {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet summary = wb.createSheet("Summary");
            summary.createRow(0).createCell(0).setCellValue("Calendar Type");
            summary.getRow(0).createCell(1).setCellValue(window.calendarType().name());
            summary.createRow(1).createCell(0).setCellValue("From");
            summary.getRow(1).createCell(1).setCellValue(window.from().toString());
            summary.createRow(2).createCell(0).setCellValue("To");
            summary.getRow(2).createCell(1).setCellValue(window.to().toString());
            summary.createRow(3).createCell(0).setCellValue("Group");
            summary.getRow(3).createCell(1).setCellValue(window.groupId() != null ? window.groupId().toString() : "ALL");
            summary.createRow(5).createCell(0).setCellValue("Total Savings");
            summary.getRow(5).createCell(1).setCellValue(totalSavings.doubleValue());
            summary.createRow(6).createCell(0).setCellValue("Total Loans");
            summary.getRow(6).createCell(1).setCellValue(totalLoans.doubleValue());
            summary.createRow(7).createCell(0).setCellValue("Interest Earned");
            summary.getRow(7).createCell(1).setCellValue(interestEarned.doubleValue());
            summary.createRow(8).createCell(0).setCellValue("Outstanding");
            summary.getRow(8).createCell(1).setCellValue(outstanding.doubleValue());

            Sheet table = wb.createSheet("Transactions");
            Row header = table.createRow(0);
            header.createCell(0).setCellValue("Transaction Type");
            header.createCell(1).setCellValue("Count");
            header.createCell(2).setCellValue("Total Amount");

            int rowIdx = 1;
            for (TransactionBreakdownRow row : breakdown) {
                Row r = table.createRow(rowIdx++);
                r.createCell(0).setCellValue(row.transactionType());
                r.createCell(1).setCellValue(row.count());
                r.createCell(2).setCellValue(row.totalAmount().doubleValue());
            }

            table.autoSizeColumn(0);
            table.autoSizeColumn(1);
            table.autoSizeColumn(2);

            File file = File.createTempFile("financial-summary-", ".xlsx", new File(ensureTempDir()));
            try (FileOutputStream fos = new FileOutputStream(file)) {
                wb.write(fos);
            }
            return file;
        }
    }

    private File buildFinancialSummaryPdf(ReportWindow window,
                                          BigDecimal totalSavings,
                                          BigDecimal totalLoans,
                                          BigDecimal interestEarned,
                                          BigDecimal outstanding,
                                          List<TransactionBreakdownRow> breakdown) throws IOException {
        File file = File.createTempFile("financial-summary-", ".pdf", new File(ensureTempDir()));
        try (PdfWriter writer = new PdfWriter(file);
             com.itextpdf.kernel.pdf.PdfDocument pdf = new com.itextpdf.kernel.pdf.PdfDocument(writer);
             Document document = new Document(pdf)) {
            document.add(new Paragraph("Financial Summary Report"));
            document.add(new Paragraph("Calendar Type: " + window.calendarType()));
            document.add(new Paragraph("From: " + window.from()));
            document.add(new Paragraph("To: " + window.to()));
            document.add(new Paragraph("Group: " + (window.groupId() != null ? window.groupId() : "ALL")));
            document.add(new Paragraph(" "));

            Table summary = new Table(2);
            summary.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Metric")));
            summary.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Amount")));
            summary.addCell("Total Savings");
            summary.addCell(totalSavings.toString());
            summary.addCell("Total Loans");
            summary.addCell(totalLoans.toString());
            summary.addCell("Interest Earned");
            summary.addCell(interestEarned.toString());
            summary.addCell("Outstanding");
            summary.addCell(outstanding.toString());
            document.add(summary);
            document.add(new Paragraph(" "));

            Table txTable = new Table(3);
            txTable.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Transaction Type")));
            txTable.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Count")));
            txTable.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Total Amount")));
            for (TransactionBreakdownRow row : breakdown) {
                txTable.addCell(row.transactionType());
                txTable.addCell(String.valueOf(row.count()));
                txTable.addCell(row.totalAmount().toString());
            }
            document.add(txTable);
        }
        return file;
    }

    private File buildAuditLogExcel(ReportWindow window, List<Map<String, Object>> rows) throws IOException {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Audit Log");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Timestamp");
            header.createCell(1).setCellValue("Action");
            header.createCell(2).setCellValue("User");
            header.createCell(3).setCellValue("Details");

            int rowNum = 1;
            for (Map<String, Object> row : rows) {
                Row r = sheet.createRow(rowNum++);
                r.createCell(0).setCellValue(String.valueOf(row.get("timestamp")));
                r.createCell(1).setCellValue(String.valueOf(row.get("action")));
                r.createCell(2).setCellValue(String.valueOf(row.get("user")));
                r.createCell(3).setCellValue(String.valueOf(row.get("details")));
            }

            File file = File.createTempFile("audit-log-", ".xlsx", new File(ensureTempDir()));
            try (FileOutputStream fos = new FileOutputStream(file)) {
                wb.write(fos);
            }
            return file;
        }
    }

    private File buildAuditLogPdf(ReportWindow window, List<Map<String, Object>> rows) throws IOException {
        File file = File.createTempFile("audit-log-", ".pdf", new File(ensureTempDir()));
        try (PdfWriter writer = new PdfWriter(file);
             com.itextpdf.kernel.pdf.PdfDocument pdf = new com.itextpdf.kernel.pdf.PdfDocument(writer);
             Document document = new Document(pdf)) {
            document.add(new Paragraph("Audit Log Report"));
            document.add(new Paragraph("Calendar Type: " + window.calendarType()));
            document.add(new Paragraph("From: " + window.from()));
            document.add(new Paragraph("To: " + window.to()));
            document.add(new Paragraph(" "));

            Table table = new Table(4);
            table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Timestamp")));
            table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Action")));
            table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("User")));
            table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Details")));
            for (Map<String, Object> row : rows) {
                table.addCell(String.valueOf(row.get("timestamp")));
                table.addCell(String.valueOf(row.get("action")));
                table.addCell(String.valueOf(row.get("user")));
                table.addCell(String.valueOf(row.get("details")));
            }
            document.add(table);
        }
        return file;
    }

    private List<TransactionBreakdownRow> buildTransactionBreakdown(List<Transaction> transactions) {
        Map<Transaction.TransactionType, List<Transaction>> grouped = transactions.stream()
                .collect(Collectors.groupingBy(Transaction::getType));

        List<TransactionBreakdownRow> rows = new ArrayList<>();
        for (Map.Entry<Transaction.TransactionType, List<Transaction>> entry : grouped.entrySet()) {
            BigDecimal total = entry.getValue().stream().map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            rows.add(new TransactionBreakdownRow(entry.getKey().name(), entry.getValue().size(), total));
        }
        rows.sort(Comparator.comparing(TransactionBreakdownRow::transactionType));
        return rows;
    }

    private List<DefaulterRow> buildDefaulterRows(ReportWindow window) {
        Instant now = Instant.now();
        List<Loan> loans;
        if (window.groupId() != null) {
            loans = loanRepo.findByGroupId(window.groupId());
        } else {
            loans = loanRepo.findByDateRange(window.from(), window.to());
        }

        return loans.stream()
                .filter(loan -> isDefaulterLoan(loan, now))
                .filter(loan -> isWithinWindow(loan.getDueDate() != null ? loan.getDueDate() : loan.getCreatedAt(), window))
                .map(loan -> {
                    BigDecimal principal = loan.getPrincipal() != null ? loan.getPrincipal() : BigDecimal.ZERO;
                    BigDecimal repaid = loan.getAmountRepaid() != null ? loan.getAmountRepaid() : BigDecimal.ZERO;
                    BigDecimal outstanding = principal.subtract(repaid).max(BigDecimal.ZERO);
                    long daysOverdue = loan.getDueDate() != null && loan.getDueDate().isBefore(now)
                            ? ChronoUnit.DAYS.between(loan.getDueDate(), now)
                            : 0;
                    int missedPayments = daysOverdue > 0 ? Math.max(1, (int) Math.ceil(daysOverdue / 30.0)) : 0;
                    BigDecimal interest = loan.getInterestAccrued() != null ? loan.getInterestAccrued() : BigDecimal.ZERO;
                    BigDecimal totalDefaulted = outstanding.add(interest);

                    return new DefaulterRow(
                            loan.getMember() != null ? loan.getMember().getFullName() : "Unknown Member",
                            loan.getId() != null ? loan.getId().toString() : "N/A",
                            outstanding,
                            missedPayments,
                            daysOverdue,
                            totalDefaulted);
                })
                .sorted(Comparator.comparingLong(DefaulterRow::daysOverdue).reversed())
                .toList();
    }

    private List<ShareOutRow> buildShareOutRows(ReportWindow window) {
        List<Member> members = window.groupId() != null ? memberRepo.findByGroup_Id(window.groupId()) : memberRepo.findAll();
        List<Transaction> transactions = getTransactions(window);
        List<Loan> loans = getLoans(window);

        Map<UUID, BigDecimal> savingsByMember = transactions.stream()
                .filter(t -> t.getType() == Transaction.TransactionType.SAVING)
                .filter(t -> t.getMember() != null)
                .collect(Collectors.groupingBy(t -> t.getMember().getId(),
                        Collectors.mapping(Transaction::getAmount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));

        Map<UUID, BigDecimal> outstandingLoansByMember = loans.stream()
                .filter(l -> l.getMember() != null)
                .filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE
                        || l.getStatus() == Loan.LoanStatus.OVERDUE
                        || l.getStatus() == Loan.LoanStatus.DEFAULTED)
                .collect(Collectors.groupingBy(l -> l.getMember().getId(),
                        Collectors.mapping(l -> {
                                    BigDecimal principal = l.getPrincipal() != null ? l.getPrincipal() : BigDecimal.ZERO;
                                    BigDecimal repaid = l.getAmountRepaid() != null ? l.getAmountRepaid() : BigDecimal.ZERO;
                                    return principal.subtract(repaid).max(BigDecimal.ZERO);
                                },
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));

        return members.stream()
                .map(member -> {
                    BigDecimal shares = member.getTotalShares() != null ? member.getTotalShares() : BigDecimal.ZERO;
                    BigDecimal savings = savingsByMember.getOrDefault(member.getId(), BigDecimal.ZERO);
                    BigDecimal loansOutstanding = outstandingLoansByMember.getOrDefault(member.getId(), BigDecimal.ZERO);
                    BigDecimal finalPayOut = shares.add(savings).subtract(loansOutstanding);

                    return new ShareOutRow(
                            member.getFullName(),
                            shares,
                            savings,
                            loansOutstanding,
                            finalPayOut);
                })
                .sorted(Comparator.comparing(ShareOutRow::memberName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
    }

    private boolean isDefaulterLoan(Loan loan, Instant now) {
        if (loan.getStatus() == Loan.LoanStatus.DEFAULTED || loan.getStatus() == Loan.LoanStatus.OVERDUE) {
            return true;
        }
        return loan.getStatus() == Loan.LoanStatus.ACTIVE
                && loan.getDueDate() != null
                && loan.getDueDate().isBefore(now)
                && loan.getPrincipal() != null
                && loan.getAmountRepaid() != null
                && loan.getAmountRepaid().compareTo(loan.getPrincipal()) < 0;
    }

    private boolean isWithinWindow(Instant timestamp, ReportWindow window) {
        return timestamp != null && !timestamp.isBefore(window.from()) && !timestamp.isAfter(window.to());
    }

    private File buildUnifiedExcel(ReportWindow window,
                                   ExportReportType reportType,
                                   List<String> actions,
                                   String search,
                                   String actionType) throws IOException {
        try (Workbook wb = new XSSFWorkbook()) {
            if (reportType == ExportReportType.FINANCIAL_SUMMARY || reportType == ExportReportType.ALL_REPORTS) {
                addFinancialSummarySheets(wb, window);
            }
            if (reportType == ExportReportType.AUDIT_LOG || reportType == ExportReportType.ALL_REPORTS) {
                addAuditLogSheet(wb, window, actions, search, actionType);
            }
            if (reportType == ExportReportType.DEFAULTER_REPORT || reportType == ExportReportType.ALL_REPORTS) {
                addDefaulterSheet(wb, window);
            }
            if (reportType == ExportReportType.SHARE_OUT_DOCUMENT || reportType == ExportReportType.ALL_REPORTS) {
                addShareOutSheet(wb, window);
            }

            File file = File.createTempFile("reports-export-", ".xlsx", new File(ensureTempDir()));
            try (FileOutputStream fos = new FileOutputStream(file)) {
                wb.write(fos);
            }
            return file;
        }
    }

    private File buildUnifiedPdf(ReportWindow window,
                                 ExportReportType reportType,
                                 List<String> actions,
                                 String search,
                                 String actionType) throws IOException {
        File file = File.createTempFile("reports-export-", ".pdf", new File(ensureTempDir()));
        try (PdfWriter writer = new PdfWriter(file);
             com.itextpdf.kernel.pdf.PdfDocument pdf = new com.itextpdf.kernel.pdf.PdfDocument(writer);
             Document document = new Document(pdf)) {
            document.add(new Paragraph("Sheba Ledger Report Export"));
            document.add(new Paragraph("Calendar Type: " + window.calendarType()));
            document.add(new Paragraph("From: " + window.from()));
            document.add(new Paragraph("To: " + window.to()));
            document.add(new Paragraph("Group: " + (window.groupId() != null ? window.groupId() : "ALL")));
            document.add(new Paragraph(" "));

            if (reportType == ExportReportType.FINANCIAL_SUMMARY || reportType == ExportReportType.ALL_REPORTS) {
                addFinancialSummaryPdfSection(document, window);
            }
            if (reportType == ExportReportType.AUDIT_LOG || reportType == ExportReportType.ALL_REPORTS) {
                addAuditLogPdfSection(document, window, actions, search, actionType);
            }
            if (reportType == ExportReportType.DEFAULTER_REPORT || reportType == ExportReportType.ALL_REPORTS) {
                addDefaulterPdfSection(document, window);
            }
            if (reportType == ExportReportType.SHARE_OUT_DOCUMENT || reportType == ExportReportType.ALL_REPORTS) {
                addShareOutPdfSection(document, window);
            }
        }
        return file;
    }

    private void addFinancialSummarySheets(Workbook wb, ReportWindow window) {
        List<Transaction> transactions = getTransactions(window);
        List<Loan> loans = getLoans(window);
        BigDecimal totalSavings = sumAmount(transactions, Transaction.TransactionType.SAVING);
        BigDecimal totalLoans = loans.stream().map(Loan::getPrincipal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal interestEarned = loans.stream().map(Loan::getInterestAccrued).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = loans.stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE || l.getStatus() == Loan.LoanStatus.OVERDUE)
                .map(l -> l.getPrincipal().subtract(l.getAmountRepaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<TransactionBreakdownRow> breakdown = buildTransactionBreakdown(transactions);

        Sheet summary = wb.createSheet("Financial Summary");
        summary.createRow(0).createCell(0).setCellValue("Total Savings");
        summary.getRow(0).createCell(1).setCellValue(totalSavings.doubleValue());
        summary.createRow(1).createCell(0).setCellValue("Total Loans");
        summary.getRow(1).createCell(1).setCellValue(totalLoans.doubleValue());
        summary.createRow(2).createCell(0).setCellValue("Interest Earned");
        summary.getRow(2).createCell(1).setCellValue(interestEarned.doubleValue());
        summary.createRow(3).createCell(0).setCellValue("Outstanding");
        summary.getRow(3).createCell(1).setCellValue(outstanding.doubleValue());

        Sheet table = wb.createSheet("Financial Tx Table");
        Row header = table.createRow(0);
        header.createCell(0).setCellValue("Transaction Type");
        header.createCell(1).setCellValue("Count");
        header.createCell(2).setCellValue("Total Amount");
        int rowIdx = 1;
        for (TransactionBreakdownRow row : breakdown) {
            Row r = table.createRow(rowIdx++);
            r.createCell(0).setCellValue(row.transactionType());
            r.createCell(1).setCellValue(row.count());
            r.createCell(2).setCellValue(row.totalAmount().doubleValue());
        }
    }

    private void addAuditLogSheet(Workbook wb,
                                  ReportWindow window,
                                  List<String> actions,
                                  String search,
                                  String actionType) {
        List<Map<String, Object>> rows = getAuditLogReport(TimePreset.CUSTOM, window.from(), window.to(), window.calendarType(), actions, window.groupId(), search, actionType);
        Sheet sheet = wb.createSheet("Audit Log");
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("Timestamp");
        header.createCell(1).setCellValue("Action");
        header.createCell(2).setCellValue("User");
        header.createCell(3).setCellValue("Details");
        int rowNum = 1;
        for (Map<String, Object> row : rows) {
            Row r = sheet.createRow(rowNum++);
            r.createCell(0).setCellValue(String.valueOf(row.get("timestamp")));
            r.createCell(1).setCellValue(String.valueOf(row.get("action")));
            r.createCell(2).setCellValue(String.valueOf(row.get("user")));
            r.createCell(3).setCellValue(String.valueOf(row.get("details")));
        }
    }

    private void addDefaulterSheet(Workbook wb, ReportWindow window) {
        List<DefaulterRow> rows = buildDefaulterRows(window);
        Sheet sheet = wb.createSheet("Defaulter Report");
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("Member Name");
        header.createCell(1).setCellValue("Loan ID");
        header.createCell(2).setCellValue("Outstanding");
        header.createCell(3).setCellValue("Missed Payments");
        header.createCell(4).setCellValue("Days Overdue");
        header.createCell(5).setCellValue("Total Defaulted Amount");

        int rowNum = 1;
        for (DefaulterRow row : rows) {
            Row r = sheet.createRow(rowNum++);
            r.createCell(0).setCellValue(row.memberName());
            r.createCell(1).setCellValue(row.loanId());
            r.createCell(2).setCellValue(row.outstanding().doubleValue());
            r.createCell(3).setCellValue(row.missedPayments());
            r.createCell(4).setCellValue(row.daysOverdue());
            r.createCell(5).setCellValue(row.totalDefaultedAmount().doubleValue());
        }
    }

    private void addShareOutSheet(Workbook wb, ReportWindow window) {
        List<ShareOutRow> rows = buildShareOutRows(window);
        Sheet sheet = wb.createSheet("Share Out Document");
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("Member Name");
        header.createCell(1).setCellValue("Shares");
        header.createCell(2).setCellValue("Savings");
        header.createCell(3).setCellValue("Loans");
        header.createCell(4).setCellValue("Final Pay Out");

        int rowNum = 1;
        for (ShareOutRow row : rows) {
            Row r = sheet.createRow(rowNum++);
            r.createCell(0).setCellValue(row.memberName());
            r.createCell(1).setCellValue(row.shares().doubleValue());
            r.createCell(2).setCellValue(row.savings().doubleValue());
            r.createCell(3).setCellValue(row.loans().doubleValue());
            r.createCell(4).setCellValue(row.finalPayOut().doubleValue());
        }
    }

    private void addFinancialSummaryPdfSection(Document document, ReportWindow window) {
        List<Transaction> transactions = getTransactions(window);
        List<Loan> loans = getLoans(window);
        BigDecimal totalSavings = sumAmount(transactions, Transaction.TransactionType.SAVING);
        BigDecimal totalLoans = loans.stream().map(Loan::getPrincipal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal interestEarned = loans.stream().map(Loan::getInterestAccrued).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = loans.stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE || l.getStatus() == Loan.LoanStatus.OVERDUE)
                .map(l -> l.getPrincipal().subtract(l.getAmountRepaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<TransactionBreakdownRow> breakdown = buildTransactionBreakdown(transactions);

        document.add(new Paragraph("Financial Summary"));
        Table summary = new Table(2);
        summary.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Metric")));
        summary.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Amount")));
        summary.addCell("Total Savings");
        summary.addCell(totalSavings.toString());
        summary.addCell("Total Loans");
        summary.addCell(totalLoans.toString());
        summary.addCell("Interest Earned");
        summary.addCell(interestEarned.toString());
        summary.addCell("Outstanding");
        summary.addCell(outstanding.toString());
        document.add(summary);

        Table txTable = new Table(3);
        txTable.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Transaction Type")));
        txTable.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Count")));
        txTable.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Total Amount")));
        for (TransactionBreakdownRow row : breakdown) {
            txTable.addCell(row.transactionType());
            txTable.addCell(String.valueOf(row.count()));
            txTable.addCell(row.totalAmount().toString());
        }
        document.add(txTable);
        document.add(new Paragraph(" "));
    }

    private void addAuditLogPdfSection(Document document,
                                       ReportWindow window,
                                       List<String> actions,
                                       String search,
                                       String actionType) {
        List<Map<String, Object>> rows = getAuditLogReport(TimePreset.CUSTOM, window.from(), window.to(), window.calendarType(), actions, window.groupId(), search, actionType);
        document.add(new Paragraph("Audit Log"));
        Table table = new Table(4);
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Timestamp")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Action")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("User")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Details")));
        for (Map<String, Object> row : rows) {
            table.addCell(String.valueOf(row.get("timestamp")));
            table.addCell(String.valueOf(row.get("action")));
            table.addCell(String.valueOf(row.get("user")));
            table.addCell(String.valueOf(row.get("details")));
        }
        document.add(table);
        document.add(new Paragraph(" "));
    }

    private void addDefaulterPdfSection(Document document, ReportWindow window) {
        List<DefaulterRow> rows = buildDefaulterRows(window);
        document.add(new Paragraph("Defaulter Report"));
        Table table = new Table(6);
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Member Name")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Loan ID")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Outstanding")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Missed Payments")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Days Overdue")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Total Defaulted Amount")));
        for (DefaulterRow row : rows) {
            table.addCell(row.memberName());
            table.addCell(row.loanId());
            table.addCell(row.outstanding().toString());
            table.addCell(String.valueOf(row.missedPayments()));
            table.addCell(String.valueOf(row.daysOverdue()));
            table.addCell(row.totalDefaultedAmount().toString());
        }
        document.add(table);
        document.add(new Paragraph(" "));
    }

    private void addShareOutPdfSection(Document document, ReportWindow window) {
        List<ShareOutRow> rows = buildShareOutRows(window);
        document.add(new Paragraph("Share Out Document"));
        Table table = new Table(5);
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Member Name")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Shares")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Savings")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Loans")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Final Pay Out")));
        for (ShareOutRow row : rows) {
            table.addCell(row.memberName());
            table.addCell(row.shares().toString());
            table.addCell(row.savings().toString());
            table.addCell(row.loans().toString());
            table.addCell(row.finalPayOut().toString());
        }
        document.add(table);
        document.add(new Paragraph(" "));
    }

    private BigDecimal sumAmount(List<Transaction> txs, Transaction.TransactionType type) {
        return txs.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private ReportWindow resolveWindow(TimePreset timePreset, Instant from, Instant to, CalendarType calendarType, UUID groupId) {
        TimePreset preset = timePreset != null ? timePreset : TimePreset.LAST_MONTH;
        CalendarType cal = calendarType != null ? calendarType : CalendarType.GREGORIAN;

        if (preset != TimePreset.CUSTOM && (from != null || to != null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'from' and 'to' are only supported with CUSTOM timePreset");
        }
        if (preset == TimePreset.CUSTOM && (from == null || to == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CUSTOM timePreset requires both 'from' and 'to'");
        }

        Instant resolvedTo;
        Instant resolvedFrom;
        if (preset == TimePreset.CUSTOM) {
            resolvedFrom = from;
            resolvedTo = to;
        } else {
            ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
            resolvedTo = now.toInstant();
            resolvedFrom = switch (preset) {
                case LAST_DAY -> now.minusDays(1).toInstant();
                case LAST_WEEK -> now.minusWeeks(1).toInstant();
                case LAST_MONTH -> now.minusMonths(1).toInstant();
                case LAST_QUARTER -> now.minusMonths(3).toInstant();
                case LAST_YEAR -> now.minusYears(1).toInstant();
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported preset");
            };
        }

        if (resolvedFrom.isAfter(resolvedTo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'from' must be before 'to'");
        }

        if (groupId != null && groupRepo.findById(groupId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown groupId");
        }

        return new ReportWindow(resolvedFrom, resolvedTo, cal, groupId);
    }

    private List<Transaction> getTransactions(ReportWindow window) {
        return window.groupId() != null
                ? txRepo.findByGroupAndDateRange(window.groupId(), window.from(), window.to())
                : txRepo.findByDateRange(window.from(), window.to());
    }

    private List<Loan> getLoans(ReportWindow window) {
        List<Loan> loans = window.groupId() != null ? loanRepo.findByGroupId(window.groupId()) : loanRepo.findAll();
        return loans.stream()
                .filter(l -> l.getCreatedAt() != null)
                .filter(l -> !l.getCreatedAt().isBefore(window.from()) && !l.getCreatedAt().isAfter(window.to()))
                .toList();
    }

    private List<String> normalizeAuditActions(List<String> actions) {
        if (actions == null || actions.isEmpty()) {
            return List.of();
        }

        return actions.stream()
                .map(this::normalizeAction)
                .filter(a -> !a.isBlank())
                .distinct()
                .toList();
    }

    private String normalizeAction(String action) {
        String normalized = normalizeStringValue(action);
        return normalized == null ? "" : normalized.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
    }

    // ── Identity-server log helpers ──────────────────────────────────────────

    private List<Map<String, Object>> fetchAndMapIdentityLogs(ReportWindow window,
                                                               List<String> actionFilters,
                                                               String search) {
        List<Map<String, Object>> rawLogs = identityClient.fetchIdentityAuditLogs(window.from(), window.to());

        if (!actionFilters.isEmpty()) {
            rawLogs = rawLogs.stream()
                    .filter(l -> actionFilters.contains(normalizeAction(String.valueOf(l.getOrDefault("action", "")))))
                    .toList();
        }
        if (window.groupId() != null) {
            String gidStr = window.groupId().toString();
            rawLogs = rawLogs.stream()
                    .filter(l -> gidStr.equals(String.valueOf(l.getOrDefault("tenantId", ""))))
                    .toList();
        }
        if (search != null && !search.isBlank()) {
            String needle = search.trim().toLowerCase(Locale.ROOT);
            rawLogs = rawLogs.stream()
                    .filter(l -> matchesIdentitySearch(l, needle))
                    .toList();
        }

        return rawLogs.stream()
                .map(l -> {
                    Map<String, Object> row = mapIdentityLogRow(l);
                    String createdAt = String.valueOf(l.getOrDefault("createdAt", ""));
                    row.put("_ts", createdAt);
                    return row;
                })
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private Map<String, Object> mapIdentityLogRow(Map<String, Object> l) {
        String id         = String.valueOf(l.getOrDefault("id", ""));
        String action     = String.valueOf(l.getOrDefault("action", "N/A"));
        String actorId    = String.valueOf(l.getOrDefault("actorId", ""));
        String actorName  = String.valueOf(l.getOrDefault("createdByName", ""));
        String ipAddress  = String.valueOf(l.getOrDefault("ipAddress", ""));
        String status     = String.valueOf(l.getOrDefault("status", ""));
        String checksum   = String.valueOf(l.getOrDefault("checksum", ""));
        String createdAt  = String.valueOf(l.getOrDefault("createdAt", ""));
        Object detailObj  = l.get("detailMap");

        String afterText = detailObj != null && !"null".equals(String.valueOf(detailObj))
                ? String.valueOf(detailObj) : "N/A";

        String actorDisplay = buildIdentityActorDisplay(actorId, actorName);
        String tsDisplay    = formatIdentityTimestamp(createdAt);
        String ipDisplay    = ipAddress.isBlank() || "null".equals(ipAddress) ? "N/A" : ipAddress;

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("logId",      "IDN-" + id);
        row.put("timestamp",  tsDisplay);
        row.put("actor",      actorDisplay);
        row.put("action",     toActionDisplay(action));
        row.put("ipAddress",  ipDisplay);
        row.put("before",     "N/A");
        row.put("after",      afterText);
        row.put("changes",    "Status: " + status + (!"N/A".equals(afterText) ? "\n\nDetails: " + afterText : ""));
        row.put("integrity",  checksum.length() >= 6 ? checksum.substring(0, 6) : checksum);
        row.put("source",     "IDENTITY");
        row.put("details",    "View");
        row.put("user",       actorDisplay);
        return row;
    }

    private Map<String, Object> mapIdentityLogDetail(Map<String, Object> l) {
        String id        = String.valueOf(l.getOrDefault("id", ""));
        String action    = String.valueOf(l.getOrDefault("action", "N/A"));
        String actorId   = String.valueOf(l.getOrDefault("actorId", ""));
        String actorName = String.valueOf(l.getOrDefault("createdByName", ""));
        String ipAddress = String.valueOf(l.getOrDefault("ipAddress", ""));
        String deviceId  = String.valueOf(l.getOrDefault("deviceId", ""));
        String status    = String.valueOf(l.getOrDefault("status", "N/A"));
        String checksum  = String.valueOf(l.getOrDefault("checksum", ""));
        String createdAt = String.valueOf(l.getOrDefault("createdAt", ""));
        Object detailObj = l.get("detailMap");

        String afterText = detailObj != null && !"null".equals(String.valueOf(detailObj))
                ? String.valueOf(detailObj) : "N/A";
        String ipDisplay = ipAddress.isBlank() || "null".equals(ipAddress)
                ? (deviceId.isBlank() || "null".equals(deviceId) ? "N/A" : deviceId)
                : ipAddress;

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("logId",              "IDN-" + id);
        detail.put("timestamp",          formatIdentityTimestamp(createdAt));
        detail.put("actor",              buildIdentityActorDisplay(actorId, actorName));
        detail.put("action",             toActionDisplay(action));
        detail.put("ipAddressOrDeviceId", ipDisplay);
        detail.put("status",             status);
        detail.put("before",             "N/A");
        detail.put("after",              afterText);
        detail.put("integrity",          checksum.length() >= 6 ? checksum.substring(0, 6) : checksum);
        detail.put("source",             "IDENTITY");
        return detail;
    }

    private String buildIdentityActorDisplay(String actorId, String actorName) {
        boolean hasId   = actorId   != null && !actorId.isBlank()   && !"null".equals(actorId);
        boolean hasName = actorName != null && !actorName.isBlank() && !"null".equals(actorName);
        if (!hasId && !hasName) return "N/A";
        if (!hasId)   return actorName;
        if (!hasName || actorName.equalsIgnoreCase(actorId)) return actorId;
        return actorId + " (" + actorName + ")";
    }

    private String formatIdentityTimestamp(String createdAt) {
        if (createdAt == null || createdAt.isBlank() || "null".equals(createdAt)) return "N/A";
        // LocalDateTime ISO format: "2024-01-01T10:00:00" or "2024-01-01T10:00:00.123456"
        return createdAt.replace('T', ' ').replaceAll("\\.[0-9]+$", "") + " UTC";
    }

    private boolean matchesIdentitySearch(Map<String, Object> l, String needle) {
        return containsIgnoreCase(String.valueOf(l.getOrDefault("action",        "")), needle)
            || containsIgnoreCase(String.valueOf(l.getOrDefault("actorId",       "")), needle)
            || containsIgnoreCase(String.valueOf(l.getOrDefault("createdByName", "")), needle)
            || containsIgnoreCase(String.valueOf(l.getOrDefault("ipAddress",     "")), needle)
            || containsIgnoreCase(String.valueOf(l.getOrDefault("status",        "")), needle)
            || containsIgnoreCase(String.valueOf(l.getOrDefault("detailMap",     "")), needle);
    }

    // ── End identity-server log helpers ──────────────────────────────────────

    private boolean matchesGroup(AuditLog log, String groupId) {
        if (log.getEntityId() != null && log.getEntityId().toString().equals(groupId)) {
            return true;
        }
        return (log.getPreValue() != null && log.getPreValue().contains(groupId))
                || (log.getPostValue() != null && log.getPostValue().contains(groupId));
    }

    private Map<String, Object> mapAuditLogRow(AuditLog log) {
        String beforeText = extractChangeText(log.getPreValue());
        String afterText = extractChangeText(log.getPostValue());
        String actorDisplay = buildActorDisplay(log);

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("logId", log.getLogId());
        row.put("timestamp", toUtcDisplay(log.getEventTimestamp()));
        row.put("actor", actorDisplay);
        row.put("action", toActionDisplay(log.getAction()));
        row.put("ipAddress", firstNonNull(normalizeStringValue(log.getIpAddress()), "N/A"));
        row.put("before", beforeText);
        row.put("after", afterText);
        row.put("changes", "Before: " + beforeText + "\n\nAfter: " + afterText);
        row.put("integrity", buildIntegrityMask(log.getLogId()));
        row.put("details", "View");

        // Backward-compatibility keys consumed by current frontend/tests.
        row.put("user", actorDisplay);
        return row;
    }

    private boolean matchesSearch(AuditLog log, String needleLowerCase) {
        return containsIgnoreCase(log.getActorId(), needleLowerCase)
                || containsIgnoreCase(log.getActorName(), needleLowerCase)
                || containsIgnoreCase(log.getAction(), needleLowerCase)
                || containsIgnoreCase(log.getIpAddress(), needleLowerCase)
                || containsIgnoreCase(log.getDeviceId(), needleLowerCase)
                || containsIgnoreCase(log.getPreValue(), needleLowerCase)
                || containsIgnoreCase(log.getPostValue(), needleLowerCase);
    }

    private boolean containsIgnoreCase(String source, String needleLowerCase) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(needleLowerCase);
    }

    private String toUtcDisplay(Instant timestamp) {
        if (timestamp == null) {
            return "N/A";
        }
        return timestamp.atOffset(ZoneOffset.UTC)
                .toLocalDateTime()
                .toString()
                .replace('T', ' ') + " UTC";
    }

    private String buildActorDisplay(AuditLog log) {
        String actorId = normalizeStringValue(log.getActorId());
        String actorName = normalizeStringValue(log.getActorName());
        if (actorId == null || actorId.isBlank()) {
            return actorName != null && !actorName.isBlank() ? actorName : "N/A";
        }
        if (actorName == null || actorName.isBlank() || actorName.equalsIgnoreCase(actorId)) {
            return actorId;
        }
        return actorId + " (" + actorName + ")";
    }

    private String toActionDisplay(String action) {
        String normalized = normalizeAction(action);
        if (normalized.isBlank()) {
            return "N/A";
        }
        String[] parts = normalized.split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isBlank()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(p.substring(0, 1)).append(p.substring(1).toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    private String extractChangeText(String raw) {
        Map<String, Object> parsed = parseJsonMap(raw);
        if (!parsed.isEmpty()) {
            return parsed.entrySet().stream()
                    .map(e -> toLabel(e.getKey()) + ": " + String.valueOf(e.getValue()))
                    .collect(Collectors.joining("; "));
        }
        String normalized = normalizeStringValue(raw);
        return normalized == null || normalized.isBlank() ? "N/A" : normalized;
    }

    private String toLabel(String key) {
        if (key == null || key.isBlank()) {
            return "Field";
        }
        String spaced = key.replace('_', ' ')
                .replaceAll("([a-z])([A-Z])", "$1 $2")
                .trim();
        if (spaced.isEmpty()) {
            return "Field";
        }
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    private String buildIntegrityMask(Long logId) {
        long value = logId != null ? logId : 0L;
        return String.format("%06d", value);
    }

    private String buildAuditDetails(AuditLog log) {
        String action = normalizeAction(log.getAction());
        Map<String, Object> pre = parseJsonMap(log.getPreValue());
        Map<String, Object> post = parseJsonMap(log.getPostValue());

        return switch (action) {
            case "LOAN_APPROVED", "LOAN_PENDING", "LOAN_REJECTED" -> {
                Object amount = firstNonNull(post.get("amount"), post.get("principal"), pre.get("amount"), pre.get("principal"));
                String loanId = log.getEntityId() != null
                        ? log.getEntityId().toString()
                        : String.valueOf(firstNonNull(post.get("loanId"), pre.get("loanId"), "N/A"));
                yield "loanId=" + loanId + ", amount=" + amount;
            }
            case "MEMBER_ADDED" -> "newMemberName=" + firstNonNull(post.get("fullName"), post.get("memberName"), pre.get("fullName"), "N/A");
            case "MEETING_HELD" -> {
                Object meetingType = firstNonNull(post.get("meetingType"), post.get("frequency"), pre.get("meetingType"), "N/A");
                Object attendance = firstNonNull(post.get("attendance"), post.get("attendeesCount"), pre.get("attendance"), "N/A");
                yield "meetingType=" + meetingType + ", attendance=" + attendance;
            }
            default -> {
                if (log.getPostValue() != null && !log.getPostValue().isBlank()) {
                    yield normalizeStringValue(log.getPostValue());
                }
                if (log.getPreValue() != null && !log.getPreValue().isBlank()) {
                    yield normalizeStringValue(log.getPreValue());
                }
                yield "N/A";
            }
        };
    }

    private Object firstNonNull(Object... values) {
        for (Object value : values) {
            if (value != null) {
                return value;
            }
        }
        return "N/A";
    }

    private Map<String, Object> parseJsonMap(String raw) {
        if (raw == null || raw.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }

    private String normalizeStringValue(String raw) {
        if (raw == null) {
            return null;
        }

        String value = raw.trim();
        if (value.isEmpty()) {
            return value;
        }

        // Some audit fields are stored as JSON string literals; unwrap them repeatedly.
        for (int i = 0; i < 3; i++) {
            try {
                String parsed = objectMapper.readValue(value, String.class);
                if (parsed == null) {
                    break;
                }
                String next = parsed.trim();
                if (next.equals(value)) {
                    break;
                }
                value = next;
            } catch (Exception ignored) {
                break;
            }
        }

        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).trim();
        }
        return value;
    }

    private void writeGroupPerformanceTable(Document document, UUID groupId) {
        List<GroupPerformanceResponse> groups = getGroupPerformance(null, groupId);
        Table table = new Table(6);
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Group Name")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Status")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Members")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Active Loans")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Outstanding")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Avg Consistency")));

        for (GroupPerformanceResponse row : groups) {
            table.addCell(row.getGroupName());
            table.addCell(row.getStatus());
            table.addCell(String.valueOf(row.getMemberCount()));
            table.addCell(String.valueOf(row.getActiveLoans()));
            table.addCell(String.valueOf(row.getOutstandingLoanBalance()));
            table.addCell(String.valueOf(row.getAverageConsistencyScore()));
        }
        document.add(table);
    }

    private void writeLoanPerformanceTable(Document document, UUID groupId, Instant from, Instant to) {
        LoanPerformanceResponse row = getLoanPerformance(groupId, from, to);
        Table table = new Table(2);
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Metric")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Value")));
        table.addCell("Total Loans");
        table.addCell(String.valueOf(row.getTotalLoans()));
        table.addCell("Active Loans");
        table.addCell(String.valueOf(row.getActiveLoans()));
        table.addCell("Paid Loans");
        table.addCell(String.valueOf(row.getPaidLoans()));
        table.addCell("Overdue Loans");
        table.addCell(String.valueOf(row.getOverdueLoans()));
        table.addCell("Defaulted Loans");
        table.addCell(String.valueOf(row.getDefaultedLoans()));
        table.addCell("Repayment Rate (%)");
        table.addCell(String.valueOf(row.getRepaymentRatePct()));
        table.addCell("Default Rate (%)");
        table.addCell(String.valueOf(row.getDefaultRatePct()));
        document.add(table);
    }

    private void writeMemberInsightsTable(Document document, UUID groupId) {
        MemberInsightsResponse memberInsights = getMemberInsights(groupId);
        Table table = new Table(5);
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Name")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Phone")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Score")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Savings")));
        table.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph("Active Loans")));

        for (MemberInsightsResponse.MemberStat row : memberInsights.getMembers()) {
            table.addCell(row.getFullName());
            table.addCell(row.getPhoneNumber());
            table.addCell(String.valueOf(row.getConsistencyScore()));
            table.addCell(String.valueOf(row.getTotalSavings()));
            table.addCell(String.valueOf(row.getActiveLoans()));
        }
        document.add(table);
    }

    private String ensureTempDir() {
        File dir = new File(tempDir);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not initialize export directory");
        }
        return dir.getAbsolutePath();
    }
}
