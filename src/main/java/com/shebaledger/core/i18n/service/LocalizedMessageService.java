package com.shebaledger.core.i18n.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * LocalizedMessageService: The central bridge for fetching UI strings from resource bundles.
 * It automatically uses the Locale set by the MemberLocaleResolver for the current thread.
 * Now dynamically sources text from PostgreSQL with static properties file fallback.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LocalizedMessageService {

    private final MessageSource messageSource;

    /**
     * Retrieves a localized string for a given key using the current thread's locale.
     * @param key The translation key (e.g., "error.insufficient_funds")
     * @return The translated string or the key itself if not found.
     */
    public String get(String key) {
        return get(key, (Object[]) null);
    }

    /**
     * Retrieves a localized string and injects dynamic arguments.
     * Example: get("meeting.reminder", "Amanuel", "2:00 PM") 
     * -> "Dear Amanuel, your meeting is at 2:00 PM"
     * @param key The translation key
     * @param args Dynamic variables to replace {0}, {1}, etc. in the template definition
     * @return The translated and formatted string
     */
    public String get(String key, Object... args) {
        Locale locale = LocaleContextHolder.getLocale();
        try {
            return messageSource.getMessage(key, args, locale);
        } catch (NoSuchMessageException e) {
            log.warn("Translation key missing: {} for locale: {}", key, locale);
            // Fallback: return the key so developers/admins can spot missing rows in the UI
            return key; 
        }
    }

    /**
     * Explicitly get a message for a specific locale (used for background tasks like SMS/USSD).
     */
    public String getForLocale(String key, Locale locale, Object... args) {
        try {
            return messageSource.getMessage(key, args, locale);
        } catch (NoSuchMessageException e) {
            log.warn("Translation key missing for explicit locale request: {} [{}]", key, locale);
            return key;
        }
    }
}
