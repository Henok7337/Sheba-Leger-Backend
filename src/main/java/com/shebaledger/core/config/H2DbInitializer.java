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

        // 2. Safely add columns using individual try-catches (H2 doesn't always support IF NOT EXISTS for columns)
        addColumnSafely("tenant_id UUID DEFAULT random_uuid()");
        addColumnSafely("subcity VARCHAR(100)");
        addColumnSafely("woreda VARCHAR(100)");
        addColumnSafely("kebele VARCHAR(100)");
        addColumnSafely("maximum_members INT");
        addColumnSafely("interest_rate DECIMAL(5,2)");
        addColumnSafely("share_value DECIMAL(19,4)");
        
        log.info("Successfully applied local H2 schema fallbacks.");
    }

    private void addColumnSafely(String columnDef) {
        try {
            jdbcTemplate.execute("ALTER TABLE locations ADD COLUMN " + columnDef);
        } catch (Exception e) {
            // Ignored - column already exists or syntax not supported by the DB dialect
            log.trace("Bypassed adding column {} : {}", columnDef, e.getMessage());
        }
    }
}
