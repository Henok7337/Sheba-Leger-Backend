package com.shebaledger.core.config;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.core.env.Environment;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.Objects;

@Component
@Slf4j
public class H2DbInitializer implements CommandLineRunner {
    private final JdbcTemplate jdbcTemplate;
    private final Environment environment;

    public H2DbInitializer(JdbcTemplate jdbcTemplate, Environment environment) {
        this.jdbcTemplate = jdbcTemplate;
        this.environment = environment;
    }

    @Override
    public void run(@NonNull String @NonNull... args) {
        String url = environment.getProperty("spring.datasource.url");
        if (url == null || !url.startsWith("jdbc:h2:")) {
            log.debug("Skipping legacy H2 schema adjustments because datasource URL is not H2: {}", url);
            return;
        }

        log.info("Checking database schema for local H2 fixes...");
        
        // 1. Drop obsolete location_name if it exists
        try (Connection conn = Objects.requireNonNull(jdbcTemplate.getDataSource()).getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            boolean exists = false;
            try (ResultSet rs = metaData.getColumns(null, null, "locations", "location_name")) {
                if (rs.next()) exists = true;
            }
            if (!exists) {
                try (ResultSet rs = metaData.getColumns(null, null, "LOCATIONS", "LOCATION_NAME")) {
                    if (rs.next()) exists = true;
                }
            }
            if (exists) {
                jdbcTemplate.execute("ALTER TABLE locations DROP COLUMN location_name");
                log.info("Successfully dropped obsolete location_name column.");
            }
        } catch (Exception e) {
            log.debug("Check for location_name bypassed: {}", e.getMessage());
        }

        // 2. Safely add legacy location columns using individual try-catches
        // (H2 doesn't always support IF NOT EXISTS for columns)
        addColumnSafely("locations", "tenant_id UUID DEFAULT random_uuid()");
        addColumnSafely("locations", "subcity VARCHAR(100)");
        addColumnSafely("locations", "woreda VARCHAR(100)");
        addColumnSafely("locations", "kebele VARCHAR(100)");
        addColumnSafely("locations", "maximum_members INT");
        addColumnSafely("locations", "interest_rate DECIMAL(5,2)");
        addColumnSafely("locations", "share_value DECIMAL(19,4)");

        // 3. Ensure loans can be linked to meetings on older local DB snapshots.
        addColumnSafely("loans", "meeting_id UUID");
        executeSafely("ALTER TABLE loans ADD CONSTRAINT fk_loans_meeting FOREIGN KEY (meeting_id) REFERENCES meetings(id)");
        executeSafely("CREATE INDEX IF NOT EXISTS idx_loans_meeting_id ON loans(meeting_id)");

        // 4. Align fraud_alerts with the current FraudAlert entity so the
        // security dashboard can query summary data without hitting stale-schema errors.
        addColumnSafely("fraud_alerts", "rule_id UUID");
        addColumnSafely("fraud_alerts", "risk_score DOUBLE PRECISION");
        addColumnSafely("fraud_alerts", "justification TEXT");
        // H2 in PostgreSQL mode maps JSONB to its internal JSON/VARCHAR type
        addColumnSafely("fraud_alerts", "evidence_data VARCHAR(8192)");
        addColumnSafely("fraud_alerts", "confirmed_fraud BOOLEAN");
        addColumnSafely("fraud_alerts", "feedback_provided_by VARCHAR(255)");
        addColumnSafely("fraud_alerts", "feedback_provided_at TIMESTAMP");
        addColumnSafely("fraud_alerts", "feedback_note VARCHAR(1000)");
        addColumnSafely("fraud_alerts", "is_shadow_mode BOOLEAN DEFAULT FALSE");
        addColumnSafely("fraud_alerts", "resolved_by VARCHAR(255)");
        addColumnSafely("fraud_alerts", "resolved_at TIMESTAMP");
        addColumnSafely("fraud_alerts", "resolution_note VARCHAR(500)");
        executeSafely("CREATE INDEX IF NOT EXISTS idx_fraud_alerts_rule_id ON fraud_alerts(rule_id)");
        executeSafely("CREATE INDEX IF NOT EXISTS idx_fraud_alerts_confirmed_fraud ON fraud_alerts(confirmed_fraud)");
        executeSafely("CREATE INDEX IF NOT EXISTS idx_fraud_alerts_shadow_mode ON fraud_alerts(is_shadow_mode)");

        // 5. Ensure audit_log_seq sequence exists (needed when the table was created
        //    before the sequence was explicitly defined in the entity).
        executeSafely("CREATE SEQUENCE IF NOT EXISTS audit_log_seq START WITH 1 INCREMENT BY 1");
        executeSafely("CREATE INDEX IF NOT EXISTS idx_audit_logs_event_ts ON audit_logs(event_timestamp)");

        log.info("Successfully applied local H2 schema fallbacks.");
    }

    private void addColumnSafely(String tableName, String columnDef) {
        try {
            jdbcTemplate.execute("ALTER TABLE " + tableName + " ADD COLUMN " + columnDef);
        } catch (Exception e) {
            // Ignored - column already exists or syntax not supported by the DB dialect
            log.trace("Bypassed adding column {}.{} : {}", tableName, columnDef, e.getMessage());
        }
    }

    private void executeSafely(String sql) {
        try {
            jdbcTemplate.execute(sql);
        } catch (Exception e) {
            // Ignored - already exists or not applicable for the current schema state
            log.trace("Bypassed SQL '{}' : {}", sql, e.getMessage());
        }
    }
}
