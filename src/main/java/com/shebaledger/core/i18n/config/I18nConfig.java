package com.shebaledger.core.i18n.config;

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
     * Configures the source for localized messages.
     * It looks for files named messages_xx.properties in the src/main/resources/i18n folder.
     */
    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        // Path to the resource bundles
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        // If a key is missing in a specific language, fallback to the default messages.properties
        messageSource.setFallbackToSystemLocale(true);
        // Cache for 1 hour in production, but reloadable without restart
        messageSource.setCacheSeconds(3600);
        return messageSource;
    }

    /**
     * Defines how the system determines the current language for a request.
     * Defaulting to English, but will prioritize the 'Accept-Language' header.
     */
    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver slr = new AcceptHeaderLocaleResolver();
        slr.setDefaultLocale(Locale.ENGLISH);
        return slr;
    }
}
