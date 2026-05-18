package com.shebaledger.core.i18n.service;

import com.shebaledger.core.i18n.entity.TranslationMessage;
import com.shebaledger.core.i18n.repository.TranslationMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.support.AbstractMessageSource;
import org.springframework.stereotype.Component;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component("databaseMessageSource")
@RequiredArgsConstructor
public class DatabaseMessageSource extends AbstractMessageSource {

    private final TranslationMessageRepository translationRepository;
    
    // Local memory cache to prevent database overhead on rapid repetitive UI requests
    private final ConcurrentHashMap<String, MessageFormat> cache = new ConcurrentHashMap<>();

    @Override
    protected MessageFormat resolveCode(String code, Locale locale) {
        String languageTag = locale.getLanguage(); // Normalizes down to "am", "om", "ti", etc.
        String cacheKey = languageTag + "_" + code;

        // Return cached format if available
        if (cache.containsKey(cacheKey)) {
            return cache.get(cacheKey);
        }

        try {
            Optional<TranslationMessage> translation = translationRepository
                    .findByMessageKeyAndLocaleAndIsActiveTrue(code, languageTag);

            if (translation.isPresent()) {
                MessageFormat messageFormat = new MessageFormat(translation.get().getTranslatedValue(), locale);
                cache.put(cacheKey, messageFormat);
                return messageFormat;
            }
        } catch (Exception e) {
            // Log database exception if database connection drops, allowing fallback mechanics to execute safely
            logger.warn("Database lookup failed for i18n key: " + code + ". Dropping down to properties fallback.", e);
        }

        // Return null to allow standard Spring fallback mechanics to cascade down to the parent properties source
        return null;
    }

    /**
     * Clears the message cache when translations are modified via the Admin management controller dashboard.
     */
    public void clearCache() {
        cache.clear();
    }
}
