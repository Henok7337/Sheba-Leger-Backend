package com.shebaledger.core.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

@Component
public class DatabaseSchemaRepairListener {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSchemaRepairListener.class);

    private final DataSource dataSource;

    public DatabaseSchemaRepairListener(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void repairSchemaOnStartup() {
        try (Connection connection = dataSource.getConnection()) {
            repairSmsSendRecordsStatusConstraint(connection);
            repairTransactionsMeetingSchema(connection);
        } catch (SQLException ex) {
            log.warn("Database schema repair skipped because it failed: {}", ex.getMessage(), ex);
        }
    }

    private void repairSmsSendRecordsStatusConstraint(Connection connection) throws SQLException {
        if (hasTable(connection, "sms_send_records")) {
            if (smsSendRecordsAllowsDisabled(connection)) {
                return;
            }

            if (isH2(connection)) {
                rebuildSmsSendRecordsTable(connection);
            } else {
                dropSmsSendRecordsCheckConstraints(connection);

                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE sms_send_records ADD CONSTRAINT sms_send_records_status_check CHECK (status IN ('IN_PROGRESS','SENT','FAILED','DISABLED'))");
                }
            }

            log.info("Ensured sms_send_records.status accepts DISABLED");
        }
    }

    private void repairTransactionsMeetingSchema(Connection connection) throws SQLException {
        if (hasTable(connection, "transactions")) {
            if (!transactionsMeetingColumnExists(connection)) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE transactions ADD COLUMN meeting_id UUID");
                }
                log.info("Added missing transactions.meeting_id column");
            }

            if (!transactionsMeetingForeignKeyExists(connection)) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE transactions ADD CONSTRAINT fk_transactions_meeting FOREIGN KEY (meeting_id) REFERENCES meetings(id)");
                }
                log.info("Added fk_transactions_meeting foreign key");
            }

            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE INDEX IF NOT EXISTS idx_transactions_meeting_id ON transactions(meeting_id)");
            }
        }
    }

    private boolean hasTable(Connection connection, String tableName) throws SQLException {
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet tables = metaData.getTables(null, null, null, new String[]{"TABLE"})) {
            while (tables.next()) {
                if (equalsIgnoreCase(tables.getString("TABLE_NAME"), tableName)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean transactionsMeetingColumnExists(Connection connection) throws SQLException {
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet columns = metaData.getColumns(null, null, null, null)) {
            while (columns.next()) {
                if (equalsIgnoreCase(columns.getString("TABLE_NAME"), "transactions")
                        && equalsIgnoreCase(columns.getString("COLUMN_NAME"), "meeting_id")) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean transactionsMeetingForeignKeyExists(Connection connection) throws SQLException {
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet importedKeys = metaData.getImportedKeys(null, null, "transactions")) {
            while (importedKeys.next()) {
                if (equalsIgnoreCase(importedKeys.getString("FKCOLUMN_NAME"), "meeting_id")
                        && equalsIgnoreCase(importedKeys.getString("PKTABLE_NAME"), "meetings")
                        && equalsIgnoreCase(importedKeys.getString("PKCOLUMN_NAME"), "id")) {
                    return true;
                }
            }
        }
        return false;
    }

    private void dropSmsSendRecordsCheckConstraints(Connection connection) throws SQLException {
        try (Statement lookup = connection.createStatement();
             ResultSet constraints = lookup.executeQuery(
                     "SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS WHERE TABLE_NAME = 'sms_send_records' AND CONSTRAINT_TYPE = 'CHECK'")) {
            while (constraints.next()) {
                String constraintName = constraints.getString(1);
                String quotedConstraintName = "\"" + constraintName.replace("\"", "\"\"") + "\"";
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE sms_send_records DROP CONSTRAINT IF EXISTS " + quotedConstraintName);
                }
            }
        }
    }

    private boolean smsSendRecordsAllowsDisabled(Connection connection) throws SQLException {
        try (Statement lookup = connection.createStatement();
             ResultSet constraints = lookup.executeQuery(
                     "SELECT CHECK_CLAUSE FROM INFORMATION_SCHEMA.CHECK_CONSTRAINTS WHERE CONSTRAINT_NAME IN (" +
                             "SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS " +
                             "WHERE TABLE_NAME = 'sms_send_records' AND CONSTRAINT_TYPE = 'CHECK')")) {
            while (constraints.next()) {
                String clause = constraints.getString(1);
                if (clause != null && clause.toUpperCase().contains("DISABLED")) {
                    return true;
                }
            }
        }
        return false;
    }

    private void rebuildSmsSendRecordsTable(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE sms_send_records_repaired (" +
                    "id UUID PRIMARY KEY, " +
                    "actor_id VARCHAR(200) NOT NULL, " +
                    "template_id UUID, " +
                    "template_name VARCHAR(100), " +
                    "template_type VARCHAR(40), " +
                    "status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS' CHECK (status IN ('IN_PROGRESS','SENT','FAILED','DISABLED')), " +
                    "recipient_count INTEGER NOT NULL, " +
                    "recipient_numbers_json TEXT, " +
                    "template_variables_json TEXT, " +
                    "request_snapshot_json TEXT, " +
                    "rendered_message TEXT, " +
                    "provider_response TEXT, " +
                    "error_detail VARCHAR(2000), " +
                    "provider VARCHAR(40) NOT NULL DEFAULT 'AFRICAS_TALKING', " +
                    "started_at TIMESTAMP NOT NULL, " +
                    "completed_at TIMESTAMP, " +
                    "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP())");

            statement.execute("INSERT INTO sms_send_records_repaired (" +
                    "id, actor_id, template_id, template_name, template_type, status, recipient_count, " +
                    "recipient_numbers_json, template_variables_json, request_snapshot_json, rendered_message, " +
                    "provider_response, error_detail, provider, started_at, completed_at, created_at) " +
                    "SELECT id, actor_id, template_id, template_name, template_type, status, recipient_count, " +
                    "recipient_numbers_json, template_variables_json, request_snapshot_json, rendered_message, " +
                    "provider_response, error_detail, provider, started_at, completed_at, created_at FROM sms_send_records");

            statement.execute("DROP TABLE sms_send_records");
            statement.execute("ALTER TABLE sms_send_records_repaired RENAME TO sms_send_records");
        }
    }

    private boolean isH2(Connection connection) throws SQLException {
        return connection.getMetaData().getDatabaseProductName().toLowerCase().contains("h2");
    }

    private boolean equalsIgnoreCase(String left, String right) {
        return left != null && left.equalsIgnoreCase(right);
    }
}

