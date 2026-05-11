package com.shebaledger.core.i18n.web;

import com.shebaledger.core.i18n.config.MemberLocaleResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Locale;

/**
 * LocaleInterceptor: Injects the user's language context into the execution thread.
 */
@Component
@RequiredArgsConstructor
public class LocaleInterceptor implements HandlerInterceptor {

    private final MemberLocaleResolver memberLocaleResolver;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Locale resolvedLocale = Locale.ENGLISH;

        // 1. Try to get language from authenticated JWT claims
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            String langClaim = jwt.getClaimAsString("lang"); // Custom claim if present
            if (langClaim != null) {
                resolvedLocale = memberLocaleResolver.toLocale(memberLocaleResolver.fromCode(langClaim));
            }
        } 
        
        // 2. Fallback to Accept-Language header (Spring's default behavior)
        if (resolvedLocale.equals(Locale.ENGLISH)) {
            resolvedLocale = request.getLocale();
        }

        // 3. Bind the locale to the current thread context
        LocaleContextHolder.setLocale(resolvedLocale);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // Clean up to prevent thread-local memory leaks
        LocaleContextHolder.resetLocaleContext();
    }
}
