package com.shebaledger.core.i18n.service;

import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TranslationValidationUtil {

    private static final Pattern DOUBLE_BRACE_PATTERN = Pattern.compile("\\{\\{([^}]+)\\}\\}");
    
    // Pattern to catch common conversational prefixes hallucinated by LLMs
    private static final Pattern CHATTER_PREFIX_PATTERN = Pattern.compile(
        "^(here is|this is|sure|translated|translation|accordingly|dear|greeting).*?:\\s*", 
        Pattern.CASE_INSENSITIVE
    );

    /**
     * Validates that the AI-generated translation matches variable structure requirements.
     * Checks if all templating tags from the original English string are preserved unchanged.
     */
    public boolean validateVariables(String originalEnglish, String translatedText) {
        if (originalEnglish == null || translatedText == null) {
            return false;
        }

        List<String> englishVars = extractVariables(originalEnglish);
        List<String> translatedVars = extractVariables(translatedText);

        return englishVars.equals(translatedVars);
    }

    /**
     * Strips common conversational prefixes hallucinated by local LLMs, 
     * returning only the clean, intended message content.
     */
    public String sanitizeTranslation(String translatedText) {
        if (translatedText == null) {
            return "";
        }
        
        String cleanText = translatedText.trim();
        
        // Strip out enclosing quotation marks if the LLM wrapped the text in them
        if (cleanText.startsWith("\"") && cleanText.endsWith("\"") && cleanText.length() > 1) {
            cleanText = cleanText.substring(1, cleanText.length() - 1).trim();
        }

        // Match and strip patterns like "Here is the translation:\n"
        Matcher matcher = CHATTER_PREFIX_PATTERN.matcher(cleanText);
        if (matcher.find()) {
            cleanText = cleanText.substring(matcher.end()).trim();
        }

        return cleanText;
    }

    /**
     * Helper method to extract dynamic placeholders within twin braces.
     */
    private List<String> extractVariables(String text) {
        List<String> variables = new ArrayList<>();
        Matcher matcher = DOUBLE_BRACE_PATTERN.matcher(text);
        while (matcher.find()) {
            variables.add(matcher.group(1).trim().toLowerCase());
        }
        return variables;
    }
}
