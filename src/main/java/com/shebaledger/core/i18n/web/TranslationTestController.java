package com.shebaledger.core.i18n.web;

import com.shebaledger.core.i18n.entity.TranslationMessage;
import com.shebaledger.core.i18n.repository.TranslationMessageRepository;
import com.shebaledger.core.i18n.service.DatabaseMessageSource;
import com.shebaledger.core.i18n.service.LocalizedMessageService;
import com.shebaledger.core.i18n.service.TranslationValidationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

/**
 * TranslationTestController: Simplified diagnostic connector optimized for raw-string testing.
 * Removes complex request bodies for hassle-free curl/Postman testing.
 */
@RestController
@RequestMapping("/api/v1/test/i18n")
@RequiredArgsConstructor
public class TranslationTestController {

    private final LocalizedMessageService localizedMessageService;
    private final TranslationMessageRepository translationRepository;
    private final DatabaseMessageSource databaseMessageSource;
    private final TranslationValidationUtil validationUtil;

    /**
     * 1. Test Key Resolution
     * Resolves a key against the database or static properties fallback.
     * * HOW TO TEST (GET):
     * /api/v1/test/i18n/resolve?key=error.insufficient_funds&lang=am&args=150.00,ETB
     */
    @GetMapping("/resolve")
    public ResponseEntity<Map<String, Object>> testResolve(
            @RequestParam String key,
            @RequestParam(defaultValue = "en") String lang,
            @RequestParam(required = false) String[] args) {

        Object[] templateArgs = (args == null) ? new Object[0] : args;
        String resolvedOutput = localizedMessageService.getForLocale(key, Locale.forLanguageTag(lang), templateArgs);

        boolean hasDbOverride = translationRepository
                .findByMessageKeyAndLocaleAndIsActiveTrue(key, lang.toLowerCase().trim())
                .isPresent();

        return ResponseEntity.ok(Map.of(
                "requestedKey", key,
                "targetLanguage", lang,
                "resolvedOutput", resolvedOutput,
                "sourcedFromDatabaseOverride", hasDbOverride
        ));
    }

    /**
     * 2. Force Database Override
     * Upserts a translation string using plain text as the request body.
     * * HOW TO TEST (PUT):
     * URL: /api/v1/test/i18n/override?key=error.insufficient_funds&lang=am
     * Content-Type: text/plain
     * Body: በቂ የገንዘብ መጠን የለም።
     */
    @PutMapping(value = "/override", consumes = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<TranslationMessage> forceOverride(
            @RequestParam String key,
            @RequestParam String lang,
            @RequestBody String plainTextValue) {

        String normalizedLang = lang.toLowerCase().trim();
        
        TranslationMessage message = translationRepository
                .findByMessageKeyAndLocaleAndIsActiveTrue(key, normalizedLang)
                .map(existing -> {
                    existing.setTranslatedValue(plainTextValue);
                    return existing;
                })
                .orElseGet(() -> TranslationMessage.builder()
                        .messageKey(key)
                        .locale(normalizedLang)
                        .translatedValue(plainTextValue)
                        .isActive(true)
                        .build());

        TranslationMessage savedRecord = translationRepository.save(message);
        databaseMessageSource.clearCache(); 
        
        return ResponseEntity.ok(savedRecord);
    }

    /**
     * 3. Validate AI Sanitation and Variables
     * Submits raw LLM generated text as plain text to test guardrail parsing.
     * * HOW TO TEST (POST):
     * URL: /api/v1/test/i18n/validate?originalEnglish=Your%20balance%20is%20{{balance}}
     * Content-Type: text/plain
     * Body: "Sure! Here is your translation: የርስዎ ቀሪ ሂሳብ {{balance}} ነው"
     */
    @PostMapping(value = "/validate", consumes = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<Map<String, Object>> testSanitationAndVariables(
            @RequestParam String originalEnglish,
            @RequestBody String rawAiPlainText) {

        String sanitizedText = validationUtil.sanitizeTranslation(rawAiPlainText);
        boolean parametersMatch = validationUtil.validateVariables(originalEnglish, sanitizedText);

        return ResponseEntity.ok(Map.of(
                "rawInput", rawAiPlainText,
                "sanitizedOutput", sanitizedText,
                "passedVariableValidation", parametersMatch
        ));
    }

    /**
     * 4. Clear Resolution Cache
     * Manual cache eviction trigger.
     * * HOW TO TEST (POST):
     * /api/v1/test/i18n/cache/clear
     */
    @PostMapping("/cache/clear")
    public ResponseEntity<Map<String, String>> clearCache() {
        databaseMessageSource.clearCache();
        return ResponseEntity.ok(Map.of("status", "Translation cache map successfully cleared."));
    }
}
