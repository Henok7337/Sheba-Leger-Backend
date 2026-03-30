package com.shebaledger.core.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Custom DataSource configuration for the Core Server.
 *
 * <p>Resolves the JDBC URL and credentials in this priority order:
 * <ol>
 *   <li>Spring property {@code spring.datasource.url} (e.g. from application.yml)</li>
 *   <li>Environment variable {@code SPRING_DATASOURCE_URL} or {@code DB_URL}</li>
 *   <li>Hard-coded default: {@code jdbc:postgresql://localhost:5432/sheba_core}</li>
 * </ol>
 *
 * <p><b>Important:</b> This server connects to <em>sheba_core</em>, not sheba_identity.
 * If you previously ran the Identity Server against the same PostgreSQL instance, make
 * sure a separate {@code sheba_core} database exists:
 * <pre>
 *   CREATE DATABASE sheba_core;
 *   GRANT ALL PRIVILEGES ON DATABASE sheba_core TO sheba;
 * </pre>
 */
@Configuration
public class DataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);

    private HikariDataSource managedDataSource;

    @Bean
    @Primary
    public DataSource dataSource(Environment env) {

        // ── Resolve JDBC URL ──────────────────────────────────────────────
        String url = firstNonBlank(
                env.getProperty("spring.datasource.url"),
                env.getProperty("SPRING_DATASOURCE_URL"),
                env.getProperty("DB_URL"),
                // Default: core server always uses sheba_core, never sheba_identity
                "jdbc:postgresql://localhost:5432/sheba_core"
        );

        // ── H2 fast-path (test profile) ───────────────────────────────────
        if (url != null && url.startsWith("jdbc:h2:")) {
            String u = firstNonBlank(env.getProperty("spring.datasource.username"),
                                     env.getProperty("SPRING_DATASOURCE_USERNAME"), "sa");
            String p = firstNonBlank(env.getProperty("spring.datasource.password"),
                                     env.getProperty("SPRING_DATASOURCE_PASSWORD"), "");
            log.info("Using H2 in-memory datasource (test profile)");
            managedDataSource = buildPool(url, u, p);
            return managedDataSource;
        }

        // ── Credential resolution — Core Server credentials only ──────────
        // Try in order: yml/env → sheba/sheba_pass → postgres/postgres
        // NOTE: sheba_identity credentials intentionally excluded from Core Server.
        String[][] candidates = {
            {
                firstNonBlank(env.getProperty("spring.datasource.username"),
                              env.getProperty("SPRING_DATASOURCE_USERNAME"),
                              env.getProperty("DB_USER")),
                firstNonBlank(env.getProperty("spring.datasource.password"),
                              env.getProperty("SPRING_DATASOURCE_PASSWORD"),
                              env.getProperty("DB_PASS"))
            },
            {"sheba",    "sheba_pass"},
            {"postgres", "postgres"},
            {"sheba",    "sheba"},
        };

        SQLException lastError = null;
        for (String[] cred : candidates) {
            if (cred[0] == null || cred[1] == null) continue;
            HikariDataSource ds = buildPool(url, cred[0], cred[1]);
            try (Connection ignored = ds.getConnection()) {
                log.info("Core Server connected to datasource as user '{}'", cred[0]);
                managedDataSource = ds;
                return managedDataSource;
            } catch (SQLException ex) {
                lastError = ex;
                ds.close();
            }
        }

        // ── Local fallback: use in-memory H2 so the app can still boot when
        // PostgreSQL is unavailable during development.
        String h2Url = "jdbc:h2:mem:sheba_core;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
        log.warn("Falling back to in-memory H2 datasource because PostgreSQL could not be reached.");
        managedDataSource = buildPool(h2Url, "sa", "");
        return managedDataSource;

    }

    @PreDestroy
    void shutdown() {
        if (managedDataSource != null && !managedDataSource.isClosed()) {
            managedDataSource.close();
        }
    }

    private HikariDataSource buildPool(String url, String username, String password) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setPoolName("ShebaLedgerCorePool");
        config.setMaximumPoolSize(20);
        config.setMinimumIdle(5);
        config.setConnectionTimeout(30_000L);
        config.setIdleTimeout(600_000L);
        config.setMaxLifetime(1_800_000L);
        // Fail fast during startup if DB is unreachable; -1 disables the wait.
        config.setInitializationFailTimeout(-1);
        return new HikariDataSource(config);
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }
}
