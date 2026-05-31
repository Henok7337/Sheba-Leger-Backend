package com.shebaledger.core.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * ThreatDetectionFilter was removed/disabled. Keep a no-op placeholder to avoid
 * compile issues in case other parts of the code reference the class. This
 * filter simply forwards all requests without performing any inspection.
 */
@Deprecated
public class ThreatDetectionFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // Intentionally no-op: threat detection disabled per operator request.
        filterChain.doFilter(request, response);
    }
}