package com.shebaledger.core.i18n.config;

import com.shebaledger.core.i18n.service.DatabaseMessageSource;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Configuration
public class I18nConfig {

    /**
     * Configures the main MessageSource bean for the application context.
     * It uses the DatabaseMessageSource to load dynamic translations from PostgreSQL,
     * and cascades down to static properties files as a reliable safety fallback layer.
     */
    @Bean
    public MessageSource messageSource(DatabaseMessageSource databaseMessageSource) {
        // Instantiate the static file message source to serve as our fallback safety layer
        ReloadableResourceBundleMessageSource fallbackMessageSource = new ReloadableResourceBundleMessageSource();
        fallbackMessageSource.setBasename("classpath:i18n/messages");
        fallbackMessageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        fallbackMessageSource.setFallbackToSystemLocale(true);
        fallbackMessageSource.setCacheSeconds(3600); // 1-hour local cache configuration

        // Inject the fallback properties source into our new database-backed implementation
        databaseMessageSource.setParentMessageSource(fallbackMessageSource);
        
        return databaseMessageSource;
    }

    /**
     * Defines how the system determines the initial fallback language context for a request.
     * Defaults to English, though it will be overwritten dynamically by the security JWT interceptor.
     */
    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver slr = new AcceptHeaderLocaleResolver();
        slr.setDefaultLocale(Locale.ENGLISH);
        return slr;
    }
}
