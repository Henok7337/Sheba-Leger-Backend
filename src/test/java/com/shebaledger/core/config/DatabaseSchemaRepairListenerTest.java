package com.shebaledger.core.config;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseSchemaRepairListenerTest {

	@Test
	void repairSchemaRestoresSmsDisabledStatusAndTransactionMeetingLink() throws Exception {
		JdbcDataSource dataSource = new JdbcDataSource();
		dataSource.setURL("jdbc:h2:mem:repair-" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_UPPER=false;DB_CLOSE_DELAY=-1");
		dataSource.setUser("sa");
		dataSource.setPassword("");

		try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
			statement.execute("CREATE TABLE meetings (id UUID PRIMARY KEY)");
			statement.execute("CREATE TABLE transactions (id UUID PRIMARY KEY, group_id UUID NOT NULL, amount NUMERIC(19,4) NOT NULL)");
			statement.execute("CREATE TABLE sms_send_records (" +
					"id UUID PRIMARY KEY, " +
					"actor_id VARCHAR(200) NOT NULL, " +
					"template_id UUID, " +
					"template_name VARCHAR(100), " +
					"template_type VARCHAR(40), " +
					"status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS' CHECK (status IN ('IN_PROGRESS','SENT','FAILED')), " +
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
					"created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
		}

		DatabaseSchemaRepairListener listener = new DatabaseSchemaRepairListener(dataSource);
		assertDoesNotThrow(listener::repairSchemaOnStartup);

		UUID meetingId = UUID.randomUUID();
		UUID transactionId = UUID.randomUUID();
		UUID groupId = UUID.randomUUID();
		UUID smsId = UUID.randomUUID();

		try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
			statement.execute("INSERT INTO meetings (id) VALUES ('" + meetingId + "')");

			assertTrue(transactionsMeetingColumnExists(connection));
			assertTrue(transactionMeetingForeignKeyExists(connection));

			statement.execute("INSERT INTO transactions (id, group_id, amount, meeting_id) VALUES ('" + transactionId + "', '" + groupId + "', 25.00, '" + meetingId + "')");

			try (PreparedStatement ps = connection.prepareStatement(
					"INSERT INTO sms_send_records (id, actor_id, status, recipient_count, started_at) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)")) {
				ps.setObject(1, smsId);
				ps.setString(2, "system");
				ps.setString(3, "DISABLED");
				ps.setInt(4, 1);
				ps.executeUpdate();
			}

			try (ResultSet rs = statement.executeQuery("SELECT status FROM sms_send_records WHERE id = '" + smsId + "'")) {
				assertTrue(rs.next());
				assertEquals("DISABLED", rs.getString(1));
			}
		}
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

	private boolean transactionMeetingForeignKeyExists(Connection connection) throws SQLException {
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

	private boolean equalsIgnoreCase(String left, String right) {
		return left != null && left.equalsIgnoreCase(right);
	}
}

