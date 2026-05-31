package com.shebaledger.core.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Seeds the "Addis Test" demo VSLA group into the Core Server database with:
 *
 *  - 1 VSLAGroup
 *  - 6 Members (Selam, Abebe, Hanna, Tigist, Dawit, Meron)
 *  - 12 monthly meetings (all CLOSED)
 *  - Full attendance records — Meron marked ABSENT at meeting 11 (fraud setup)
 *  - Monthly savings transactions (months 1–10 for all, 11–12 for clean members)
 *  - Loan repayments for Selam and Tigist
 *  - 3 loans: Selam (PAID), Tigist (ACTIVE), Dawit (OVERDUE)
 *  - Fraud transactions:
 *      • Dawit: 12 SAVING transactions in 45 min  → VELOCITY_VIOLATION
 *      • Meron: SAVING at meeting 11 despite ABSENT → ACCOUNT_TAKEOVER_RISK
 *      • Selam: WITHDRAWAL of 8,000 ETB (32× avg)  → UNUSUAL_WITHDRAWAL
 *  - 3 pre-built FraudAlert records (CRITICAL, HIGH, MEDIUM)
 *
 * Fixed UUIDs — safe to re-run (ON CONFLICT DO NOTHING throughout).
 *
 * Group ID:    de000003-0000-0000-0000-000000000001
 * Member IDs:  de000004-0000-0000-0000-00000000000{1-6}
 * Meeting IDs: de000005-0000-0000-0000-00000000000{01-12}
 */
@Component
@Order(3)
@Slf4j
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    // ── Fixed anchor IDs ─────────────────────────────────────────────────────
    private static final String GRP = "de000003-0000-0000-0000-000000000001";

    private static final String M1 = "de000004-0000-0000-0000-000000000001"; // Selam      (Chairperson)
    private static final String M2 = "de000004-0000-0000-0000-000000000002"; // Abebe      (Treasurer)
    private static final String M3 = "de000004-0000-0000-0000-000000000003"; // Hanna      (Secretary)
    private static final String M4 = "de000004-0000-0000-0000-000000000004"; // Tigist     (Member)
    private static final String M5 = "de000004-0000-0000-0000-000000000005"; // Dawit      (Fraudster - velocity)
    private static final String M6 = "de000004-0000-0000-0000-000000000006"; // Meron      (Fraudster - attendance spoof)

    // Identity-server user IDs — must match identity server DemoDataInitializer
    private static final String U1 = "de000002-0000-0000-0000-000000000001";
    private static final String U2 = "de000002-0000-0000-0000-000000000002";
    private static final String U3 = "de000002-0000-0000-0000-000000000003";
    private static final String U4 = "de000002-0000-0000-0000-000000000004";
    private static final String U5 = "de000002-0000-0000-0000-000000000005";
    private static final String U6 = "de000002-0000-0000-0000-000000000006";

    // Fraud rule IDs (seeded by FraudRulesInitializer)
    private static final String RULE_INTEGRITY = "d4e5f6a7-b8c9-0d1e-2f3a-4b5c6d7e8f9a";

    // Pre-defined fraud transaction IDs (referenced by FraudAlert records)
    private static final String TX_DAWIT_V1  = "de000007-0001-0001-0001-000000000001";
    private static final String TX_MERON     = "de000007-0002-0001-0001-000000000001";
    private static final String TX_SELAM_WD  = "de000007-0003-0001-0001-000000000001";

    @Override
    public void run(String... args) {
        try {
            Integer meetings = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM meetings WHERE group_id = ?::uuid",
                    Integer.class, GRP);
            if (meetings != null && meetings >= 12) {
                log.debug("DemoDataInitializer — Addis Test full demo data already present, skipping.");
                return;
            }
            // Group/members may already exist (partial seed from earlier crash) — that's fine,
            // ON CONFLICT DO NOTHING handles duplicates in every INSERT below.
        } catch (Exception e) {
            log.warn("DemoDataInitializer — could not check meetings table: {}", e.getMessage());
            return;
        }

        log.info("DemoDataInitializer — seeding Addis Test VSLA group with full demo history.");
        seedGroup();
        seedMembers();
        seedMeetings();
        seedAttendance();
        seedNormalTransactions();
        seedFraudTransactions();
        seedLoans();
        seedFraudAlerts();
        log.info("DemoDataInitializer — Addis Test demo data seeded successfully.");
    }

    // ── VSLAGroup ─────────────────────────────────────────────────────────────
    private void seedGroup() {
        jdbcTemplate.update("""
                INSERT INTO vsla_groups
                    (id, group_name, share_value, interest_rate, total_capital, status, created_at, updated_at)
                VALUES
                    (?::uuid, 'Addis Test', 100.0000, 0.1000, 48750.0000, 'ACTIVE', NOW(), NOW())
                ON CONFLICT (id) DO NOTHING
                """, GRP);
    }

    // ── Members ───────────────────────────────────────────────────────────────
    private void seedMembers() {
        Object[][] members = {
            {M1, U1, "Selam Tadesse",  "+251911200001", 3000.0, 88},
            {M2, U2, "Abebe Girma",    "+251911200002", 3600.0, 85},
            {M3, U3, "Hanna Bekele",   "+251911200003", 2400.0, 82},
            {M4, U4, "Tigist Alemu",   "+251911200004", 2700.0, 79},
            {M5, U5, "Dawit Haile",    "+251911200005", 1750.0, 38},
            {M6, U6, "Meron Yohannes", "+251911200006", 2475.0, 42},
        };
        for (Object[] m : members) {
            jdbcTemplate.update("""
                    INSERT INTO members
                        (id, identity_user_id, full_name, phone_number, consistency_score,
                         total_savings, total_shares, status, preferred_language, group_id,
                         created_at, updated_at)
                    VALUES (?::uuid, ?, ?, ?, ?, ?, 0.0000, 'ACTIVE', 'AMHARIC', ?::uuid, NOW(), NOW())
                    ON CONFLICT (id) DO NOTHING
                    """,
                    m[0], m[1], m[2], m[3], m[5], m[4], GRP);
        }
    }

    // ── Meetings ──────────────────────────────────────────────────────────────
    private void seedMeetings() {
        for (int i = 1; i <= 12; i++) {
            Instant when = monthsAgo(13 - i);
            jdbcTemplate.update("""
                    INSERT INTO meetings
                        (id, group_id, confirmation_message, started_by, status,
                         started_at, scheduled_at, closed_at)
                    VALUES (?::uuid, ?::uuid, ?, 'Selam Tadesse', 'CLOSED', ?, ?, ?)
                    ON CONFLICT (id) DO NOTHING
                    """,
                    meetingId(i), GRP,
                    "Monthly meeting #" + i + " — Addis Test VSLA",
                    ts(when), ts(when), ts(when.plus(2, ChronoUnit.HOURS)));
        }
    }

    // ── Attendance ────────────────────────────────────────────────────────────
    private void seedAttendance() {
        String[] all   = {M1, M2, M3, M4, M5, M6};
        String[] noM6  = {M1, M2, M3, M4, M5};

        for (int mtg = 1; mtg <= 12; mtg++) {
            String mid = meetingId(mtg);
            String[] presentList = (mtg == 11) ? noM6 : all;

            for (String mem : presentList) {
                jdbcTemplate.update("""
                        INSERT INTO meeting_attendance (id, meeting_id, member_id, status, marked_by, created_at, updated_at)
                        VALUES (gen_random_uuid(), ?::uuid, ?::uuid, 'PRESENT', 'Selam Tadesse', NOW(), NOW())
                        ON CONFLICT (meeting_id, member_id) DO NOTHING
                        """, mid, mem);
            }
            if (mtg == 11) {
                jdbcTemplate.update("""
                        INSERT INTO meeting_attendance (id, meeting_id, member_id, status, marked_by, created_at, updated_at)
                        VALUES (gen_random_uuid(), ?::uuid, ?::uuid, 'ABSENT', 'Selam Tadesse', NOW(), NOW())
                        ON CONFLICT (meeting_id, member_id) DO NOTHING
                        """, mid, M6);
            }
        }
    }

    // ── Normal transactions ───────────────────────────────────────────────────
    private void seedNormalTransactions() {
        // Months 1–10: all 6 members save each month
        Object[][] amounts = {
            {M1, 250.0}, {M2, 300.0}, {M3, 200.0},
            {M4, 225.0}, {M5, 175.0}, {M6, 225.0},
        };
        for (Object[] row : amounts) {
            String mem = (String) row[0];
            double amt = (double) row[1];
            for (int m = 1; m <= 10; m++) {
                Instant txTime = monthsAgo(13 - m);
                jdbcTemplate.update("""
                        INSERT INTO transactions
                            (id, member_id, group_id, meeting_id, amount, type,
                             sync_status, transaction_timestamp, origin_device, created_at)
                        VALUES (gen_random_uuid(), ?::uuid, ?::uuid, ?::uuid, ?, 'SAVING',
                                'SYNCED', ?, 'SECRETARY_TABLET', ?)
                        ON CONFLICT (id) DO NOTHING
                        """,
                        mem, GRP, meetingId(m), amt, ts(txTime), ts(txTime));
            }
        }

        // Months 11–12: only clean members (M1–M4)
        Object[][] clean = {{M1, 250.0}, {M2, 300.0}, {M3, 200.0}, {M4, 225.0}};
        for (Object[] row : clean) {
            String mem = (String) row[0];
            double amt = (double) row[1];
            for (int m = 11; m <= 12; m++) {
                Instant txTime = monthsAgo(13 - m);
                jdbcTemplate.update("""
                        INSERT INTO transactions
                            (id, member_id, group_id, meeting_id, amount, type,
                             sync_status, transaction_timestamp, origin_device, created_at)
                        VALUES (gen_random_uuid(), ?::uuid, ?::uuid, ?::uuid, ?, 'SAVING',
                                'SYNCED', ?, 'SECRETARY_TABLET', ?)
                        ON CONFLICT (id) DO NOTHING
                        """,
                        mem, GRP, meetingId(m), amt, ts(txTime), ts(txTime));
            }
        }

        // Loan repayments: Selam months 3–9, Tigist months 6–10
        for (int m = 3; m <= 9; m++) {
            Instant txTime = monthsAgo(13 - m);
            jdbcTemplate.update("""
                    INSERT INTO transactions
                        (id, member_id, group_id, meeting_id, amount, type,
                         sync_status, transaction_timestamp, origin_device, created_at)
                    VALUES (gen_random_uuid(), ?::uuid, ?::uuid, ?::uuid, 290.0, 'REPAYMENT',
                            'SYNCED', ?, 'SECRETARY_TABLET', ?)
                    ON CONFLICT (id) DO NOTHING
                    """, M1, GRP, meetingId(m), ts(txTime), ts(txTime));
        }
        for (int m = 6; m <= 10; m++) {
            Instant txTime = monthsAgo(13 - m);
            jdbcTemplate.update("""
                    INSERT INTO transactions
                        (id, member_id, group_id, meeting_id, amount, type,
                         sync_status, transaction_timestamp, origin_device, created_at)
                    VALUES (gen_random_uuid(), ?::uuid, ?::uuid, ?::uuid, 220.0, 'REPAYMENT',
                            'SYNCED', ?, 'SECRETARY_TABLET', ?)
                    ON CONFLICT (id) DO NOTHING
                    """, M4, GRP, meetingId(m), ts(txTime), ts(txTime));
        }
    }

    // ── Fraud transactions ────────────────────────────────────────────────────
    private void seedFraudTransactions() {
        // Scenario 1 — Dawit: 12 SAVING transactions within 45 minutes
        Instant base = Instant.now().minus(15, ChronoUnit.DAYS);
        jdbcTemplate.update("""
                INSERT INTO transactions
                    (id, member_id, group_id, meeting_id, amount, type,
                     sync_status, transaction_timestamp, origin_device, created_at)
                VALUES (?::uuid, ?::uuid, ?::uuid, ?::uuid, 500.0, 'SAVING',
                        'SYNCED', ?, 'UNKNOWN_DEVICE_77B2', ?)
                ON CONFLICT (id) DO NOTHING
                """, TX_DAWIT_V1, M5, GRP, meetingId(12), ts(base), ts(base));

        for (int i = 2; i <= 12; i++) {
            Instant txTime = base.plus(i * 4L, ChronoUnit.MINUTES);
            jdbcTemplate.update("""
                    INSERT INTO transactions
                        (id, member_id, group_id, meeting_id, amount, type,
                         sync_status, transaction_timestamp, origin_device, created_at)
                    VALUES (gen_random_uuid(), ?::uuid, ?::uuid, ?::uuid, ?, 'SAVING',
                            'SYNCED', ?, 'UNKNOWN_DEVICE_77B2', ?)
                    ON CONFLICT (id) DO NOTHING
                    """,
                    M5, GRP, meetingId(12), 400.0 + (i * 50.0), ts(txTime), ts(txTime));
        }

        // Scenario 2 — Meron: SAVING at meeting 11 while ABSENT
        Instant mtg11Time = Instant.now().minus(45, ChronoUnit.DAYS);
        jdbcTemplate.update("""
                INSERT INTO transactions
                    (id, member_id, group_id, meeting_id, amount, type,
                     sync_status, transaction_timestamp, origin_device, created_at)
                VALUES (?::uuid, ?::uuid, ?::uuid, ?::uuid, 225.0, 'SAVING',
                        'SYNCED', ?, 'MERON_PHONE_XR12', ?)
                ON CONFLICT (id) DO NOTHING
                """, TX_MERON, M6, GRP, meetingId(11), ts(mtg11Time), ts(mtg11Time));

        // Scenario 3 — Selam: WITHDRAWAL of 8,000 ETB (32× her monthly avg of 250)
        Instant wdTime = Instant.now().minus(8, ChronoUnit.DAYS);
        jdbcTemplate.update("""
                INSERT INTO transactions
                    (id, member_id, group_id, meeting_id, amount, type,
                     sync_status, transaction_timestamp, origin_device, created_at)
                VALUES (?::uuid, ?::uuid, ?::uuid, NULL, 8000.0, 'WITHDRAWAL',
                        'SYNCED', ?, 'SECRETARY_TABLET', ?)
                ON CONFLICT (id) DO NOTHING
                """, TX_SELAM_WD, M1, GRP, ts(wdTime), ts(wdTime));
    }

    // ── Loans ─────────────────────────────────────────────────────────────────
    private void seedLoans() {
        Instant selamDue = Instant.now().minus(90, ChronoUnit.DAYS);
        jdbcTemplate.update("""
                INSERT INTO loans
                    (id, member_id, principal, interest_accrued, amount_repaid,
                     due_date, status, risk_score, risk_justification, created_at, updated_at)
                VALUES ('de000009-0001-0001-0001-000000000001'::uuid, ?::uuid,
                        2000.0000, 200.0000, 2200.0000, ?, 'PAID', 20,
                        'Consistent repayment history — low risk.', NOW(), NOW())
                ON CONFLICT (id) DO NOTHING
                """, M1, ts(selamDue));

        Instant tigistDue = Instant.now().plus(60, ChronoUnit.DAYS);
        jdbcTemplate.update("""
                INSERT INTO loans
                    (id, member_id, principal, interest_accrued, amount_repaid,
                     due_date, status, risk_score, risk_justification, created_at, updated_at)
                VALUES ('de000009-0002-0001-0001-000000000001'::uuid, ?::uuid,
                        1500.0000, 150.0000, 1100.0000, ?, 'ACTIVE', 35,
                        'Partial repayment on track — moderate risk.', NOW(), NOW())
                ON CONFLICT (id) DO NOTHING
                """, M4, ts(tigistDue));

        Instant dawitDue = Instant.now().minus(30, ChronoUnit.DAYS);
        jdbcTemplate.update("""
                INSERT INTO loans
                    (id, member_id, principal, interest_accrued, amount_repaid,
                     due_date, status, risk_score, risk_justification, created_at, updated_at)
                VALUES ('de000009-0003-0001-0001-000000000001'::uuid, ?::uuid,
                        1000.0000, 100.0000, 0.0000, ?, 'OVERDUE', 88,
                        'Zero repayment. Velocity fraud detected. Account under review.',
                        NOW(), NOW())
                ON CONFLICT (id) DO NOTHING
                """, M5, ts(dawitDue));
    }

    // ── Fraud Alerts ──────────────────────────────────────────────────────────
    private void seedFraudAlerts() {
        // Alert 1 — Dawit VELOCITY_VIOLATION — CRITICAL
        jdbcTemplate.update("""
                INSERT INTO fraud_alerts
                    (alert_id, member_id, group_id, transaction_id, severity, alert_type,
                     description, is_active, risk_score, justification, rule_id, created_at)
                VALUES
                    ('de000008-0000-0000-0000-000000000001'::uuid,
                     ?::uuid, ?::uuid, ?::uuid,
                     'CRITICAL', 'VELOCITY_VIOLATION',
                     'Member Dawit Haile submitted 12 SAVING transactions within 45 minutes from an '
                     || 'unregistered device (UNKNOWN_DEVICE_77B2). Velocity limit is 10 per hour. '
                     || 'Pattern is consistent with automated ledger inflation fraud.',
                     true, 0.94,
                     'Velocity heuristic: 12 txns in 44 min from unknown device. '
                     || 'Member average is 1 txn/month. Risk score: 0.94.',
                     NULL, ?)
                ON CONFLICT (alert_id) DO NOTHING
                """, M5, GRP, TX_DAWIT_V1, ts(Instant.now().minus(15, ChronoUnit.DAYS)));

        // Alert 2 — Meron ACCOUNT_TAKEOVER_RISK — HIGH
        jdbcTemplate.update("""
                INSERT INTO fraud_alerts
                    (alert_id, member_id, group_id, transaction_id, severity, alert_type,
                     description, is_active, risk_score, justification, rule_id, created_at)
                VALUES
                    ('de000008-0000-0000-0000-000000000002'::uuid,
                     ?::uuid, ?::uuid, ?::uuid,
                     'HIGH', 'ACCOUNT_TAKEOVER_RISK',
                     'Member Meron Yohannes has a SAVING transaction recorded at Meeting #11 '
                     || 'but attendance records confirm she was officially marked ABSENT. '
                     || 'Indicates possible attendance spoofing or unauthorised transaction submission.',
                     true, 0.87,
                     'Attendance Gate rule triggered: SAVING transaction exists for a meeting '
                     || 'where member attendance_status = ABSENT. Rule: ATTENDANCE_GATE.',
                     ?::uuid, ?)
                ON CONFLICT (alert_id) DO NOTHING
                """, M6, GRP, TX_MERON, RULE_INTEGRITY,
                ts(Instant.now().minus(45, ChronoUnit.DAYS)));

        // Alert 3 — Selam UNUSUAL_WITHDRAWAL — MEDIUM
        jdbcTemplate.update("""
                INSERT INTO fraud_alerts
                    (alert_id, member_id, group_id, transaction_id, severity, alert_type,
                     description, is_active, risk_score, justification, rule_id, created_at)
                VALUES
                    ('de000008-0000-0000-0000-000000000003'::uuid,
                     ?::uuid, ?::uuid, ?::uuid,
                     'MEDIUM', 'UNUSUAL_WITHDRAWAL',
                     'Member Selam Tadesse made a WITHDRAWAL of ETB 8,000 — 32x her 12-month '
                     || 'average saving of ETB 250. This exceeds the 3x average threshold '
                     || 'and warrants administrative review before processing.',
                     true, 0.67,
                     'Unusual withdrawal heuristic: amount (8000) is 32x member average (250). '
                     || 'Threshold is 3x. Member has good standing — may be legitimate.',
                     NULL, ?)
                ON CONFLICT (alert_id) DO NOTHING
                """, M1, GRP, TX_SELAM_WD,
                ts(Instant.now().minus(8, ChronoUnit.DAYS)));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private static String meetingId(int n) {
        return String.format("de000005-0000-0000-0000-%012d", n);
    }

    private static Instant monthsAgo(int months) {
        return Instant.now().minus(months * 30L, ChronoUnit.DAYS);
    }

    /** PostgreSQL JDBC cannot infer the SQL type for java.time.Instant — wrap it. */
    private static Timestamp ts(Instant i) {
        return Timestamp.from(i);
    }
}
