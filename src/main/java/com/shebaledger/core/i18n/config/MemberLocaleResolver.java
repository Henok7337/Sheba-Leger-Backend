package com.shebaledger.core.i18n.config;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MemberLocaleResolver {

    private final MemberRepository memberRepository;

    /**
     * Resolves the Locale based on a Member's preferredLanguage enum.
     * Maps Member.Language (AMHARIC, OROMO, TIGRINYA, ENGLISH) to Java Locale.
     */
    public Locale resolveMemberLocale(String phoneNumber) {
        return memberRepository.findByPhoneNumber(phoneNumber)
                .map(Member::getPreferredLanguage)
                .map(this::toLocale)
                .orElse(Locale.ENGLISH); // System default
    }

    /**
     * Helper to convert our internal Language enum to a standard Java Locale.
     */
    public Locale toLocale(Member.Language language) {
        if (language == null) return Locale.ENGLISH;
        
        return switch (language) {
            case AMHARIC -> Locale.forLanguageTag("am");
            case OROMO -> Locale.forLanguageTag("om");
            case TIGRINYA -> Locale.forLanguageTag("ti");
            default -> Locale.ENGLISH;
        };
    }

    /**
     * Map a string code (from JWT or Accept-Language Header) to our internal Enum.
     * Uses robust parsing to strip away regional variations (e.g., "am-ET" becomes "am").
     */
    public Member.Language fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Member.Language.ENGLISH;
        }

        // Standardize headers that use underscores instead of hyphens (e.g., "am_ET" -> "am-ET")
        String standardizedCode = code.replace("_", "-").trim();

        // Use Java standard BCP 47 parsing to extract the lower-case two-letter base language code
        String baseLanguage = Locale.forLanguageTag(standardizedCode).getLanguage();

        return switch (baseLanguage) {
            case "am" -> Member.Language.AMHARIC;
            case "om" -> Member.Language.OROMO;
            case "ti" -> Member.Language.TIGRINYA;
            default -> Member.Language.ENGLISH;
        };
    }
}
