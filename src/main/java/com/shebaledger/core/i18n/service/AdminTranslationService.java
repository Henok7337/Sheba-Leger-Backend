package com.shebaledger.core.i18n.service;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.SmsTemplate;
import com.shebaledger.core.repository.SmsTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * AdminTranslationService: Powered by Spring AI.
 * Assists NGO Admins by pre-translating templates into Amharic, Oromo, and Tigrinya.
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "spring.ai", name = "enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class AdminTranslationService {

    private final ChatClient shebaChatClient;
    private final SmsTemplateRepository templateRepository;
    private final TranslationValidationUtil validationUtil;

    /**
     * Takes an English template and generates localized versions.
     * @param masterTemplate The source template (usually English)
     */
    @Transactional
    public void generateAllTranslations(SmsTemplate masterTemplate) {
        List<Member.Language> targetLanguages = Arrays.asList(
                Member.Language.AMHARIC, 
                Member.Language.OROMO, 
                Member.Language.TIGRINYA
        );

        for (Member.Language lang : targetLanguages) {
            try {
                String rawTranslatedBody = translateText(masterTemplate.getBody(), lang);
                
                // Sanitize structural hallucinations or prefixes added by the local LLM
                String sanitizedBody = validationUtil.sanitizeTranslation(rawTranslatedBody);
                
                // Ensure structural dynamic parameters were not corrupted by the LLM
                if (!validationUtil.validateVariables(masterTemplate.getBody(), sanitizedBody)) {
                    log.error("Rejecting AI translation for template {} in {} due to variable mismatch or corruption.", 
                            masterTemplate.getTemplateName(), lang);
                    continue; // Skip saving this translation layout to preserve runtime platform stability
                }
                
                SmsTemplate localized = SmsTemplate.builder()
                        .templateName(masterTemplate.getTemplateName() + "_" + lang.name())
                        .type(masterTemplate.getType())
                        .body(sanitizedBody)
                        .active(true)
                        .description("AI Generated translation for " + lang.name())
                        .build();
                
                templateRepository.save(localized);
                log.info("Successfully generated {} translation for template {}", lang, masterTemplate.getTemplateName());
            } catch (Exception e) {
                log.error("Failed to generate {} translation for template {}: {}", 
                        lang, masterTemplate.getTemplateName(), e.getMessage());
            }
        }
    }

    private String translateText(String text, Member.Language targetLang) {
        return shebaChatClient.prompt()
                .system("You are a professional translator specializing in Ethiopian financial dialects. " +
                        "Translate the following SMS template into " + targetLang.name() + ". " +
                        "CRITICAL: Keep all variables inside double curly braces like {{amount}} or {{memberName}} exactly as they are. " +
                        "Do not include conversational filler, introductory remarks, or text outside of the direct translation context. " +
                        "Keep the tone professional and trustworthy for a VSLA banking application.")
                .user(text)
                .call()
                .content();
    }
}
