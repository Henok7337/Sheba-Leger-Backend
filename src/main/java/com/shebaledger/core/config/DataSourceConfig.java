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

@Configuration
public class DataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);

    private HikariDataSource managedDataSource;

    @Bean
    @Primary
    public DataSource dataSource(Environment env) {
        String url = firstNonBlank(
                env.getProperty("spring.datasource.url"),
                env.getProperty("SPRING_DATASOURCE_URL"),
                env.getProperty("DB_URL"),
                "jdbc:postgresql://localhost:5432/sheba_core"
        );

        if (isH2Url(url)) {
            String u = firstNonBlank(env.getProperty("spring.datasource.username"),
                                     env.getProperty("SPRING_DATASOURCE_USERNAME"), "sa");
            String p = firstNonBlank(env.getProperty("spring.datasource.password"),
                                     env.getProperty("SPRING_DATASOURCE_PASSWORD"), "");
            HikariDataSource ds = buildPool(url, u, p);
            try (Connection ignored = ds.getConnection()) {
                log.info("Using H2 datasource at '{}'", url);
                managedDataSource = ds;
                return managedDataSource;
            } catch (SQLException ex) {
                ds.close();
                if (isFileBasedH2(url)) {
                    log.warn("File-based H2 datasource at '{}' is unavailable or corrupted. Falling back to in-memory H2.", url, ex);
                    managedDataSource = buildFallbackH2DataSource();
                    return managedDataSource;
                }
                throw new IllegalStateException("H2 datasource is unreachable", ex);
            }
        }

        String username = firstNonBlank(env.getProperty("spring.datasource.username"),
                              env.getProperty("SPRING_DATASOURCE_USERNAME"),
                              env.getProperty("DB_USER"));
        String password = firstNonBlank(env.getProperty("spring.datasource.password"),
                              env.getProperty("SPRING_DATASOURCE_PASSWORD"),
                              env.getProperty("DB_PASS"));

        if (username != null && password != null) {
            HikariDataSource ds = buildPool(url, username, password);
            try (Connection ignored = ds.getConnection()) {
                log.info("Core Server connected to datasource as user '{}'", username);
                managedDataSource = ds;
                return managedDataSource;
            } catch (SQLException ex) {
                ds.close();

                boolean requirePostgres = env.getProperty("spring.datasource.require-postgres", Boolean.class, false);
                if (requirePostgres) {
                    throw new IllegalStateException("PostgreSQL datasource is unreachable with configured credentials", ex);
                }

                log.warn("PostgreSQL datasource at '{}' is unavailable. Falling back to in-memory H2 datasource for local development.", url, ex);
            }
        }

        managedDataSource = buildFallbackH2DataSource();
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
        config.setInitializationFailTimeout(-1);
        return new HikariDataSource(config);
    }

    private HikariDataSource buildFallbackH2DataSource() {
        String h2Url = "jdbc:h2:mem:sheba_core_local;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;INIT=CREATE SCHEMA IF NOT EXISTS public";
        log.info("Using in-memory H2 datasource for local development");
        return buildPool(h2Url, "sa", "");
    }

    private static boolean isH2Url(String url) {
        return url != null && url.startsWith("jdbc:h2:");
    }

    private static boolean isFileBasedH2(String url) {
        return url != null && url.startsWith("jdbc:h2:file:");
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }
}
