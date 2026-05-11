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
            case AMHARIC -> new Locale("am");
            case OROMO -> new Locale("om");
            case TIGRINYA -> new Locale("ti");
            default -> Locale.ENGLISH;
        };
    }

    /**
     * Map a string code (from JWT or Header) to our internal Enum.
     */
    public Member.Language fromCode(String code) {
        if (code == null) return Member.Language.ENGLISH;
        return switch (code.toLowerCase()) {
            case "am" -> Member.Language.AMHARIC;
            case "om" -> Member.Language.OROMO;
            case "ti" -> Member.Language.TIGRINYA;
            default -> Member.Language.ENGLISH;
        };
    }
}
