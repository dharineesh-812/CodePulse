package com.codepulse.auth.security;

import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.exception.ApiErrorResponse;
import com.codepulse.auth.token.TokenHashUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Enforces Origin/Referer and double-submit XSRF cookie checks on cookie-authenticated
 * endpoints (/api/auth/refresh and /api/auth/logout).
 */
@Component
public class CsrfProtectionFilter extends OncePerRequestFilter {

    public static final String CSRF_HEADER_NAME = "X-XSRF-TOKEN";
    private static final Set<String> PROTECTED_PATHS = Set.of("/api/auth/refresh", "/api/auth/logout");

    private final AuthProperties authProperties;
    private final ObjectMapper objectMapper;

    public CsrfProtectionFilter(AuthProperties authProperties, ObjectMapper objectMapper) {
        this.authProperties = authProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!authProperties.csrfProtectionEnabled()) {
            return true;
        }
        return !"POST".equalsIgnoreCase(request.getMethod())
                || !PROTECTED_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!isAllowedOrigin(request)) {
            writeForbidden(request, response, "CSRF validation failed: disallowed origin");
            return;
        }

        String refreshCookie = readCookie(request, authProperties.cookie().refreshName());
        if (refreshCookie != null && !refreshCookie.isBlank()) {
            String csrfCookie = readCookie(request, authProperties.cookie().csrfName());
            String csrfHeader = request.getHeader(CSRF_HEADER_NAME);
            if (csrfCookie == null || csrfHeader == null
                    || csrfCookie.isBlank()
                    || !TokenHashUtil.constantTimeEquals(csrfCookie, csrfHeader)) {
                writeForbidden(request, response, "CSRF validation failed: missing or invalid CSRF token");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAllowedOrigin(HttpServletRequest request) {
        Set<String> allowed = new HashSet<>(
                authProperties.corsAllowedOrigins() == null ? List.of() : authProperties.corsAllowedOrigins()
        );
        String origin = request.getHeader("Origin");
        if (origin != null && !origin.isBlank()) {
            return allowed.contains(origin);
        }
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            try {
                URI uri = URI.create(referer);
                String refOrigin = uri.getScheme() + "://" + uri.getAuthority();
                return allowed.contains(refOrigin);
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
        // Non-browser clients without Origin/Referer proceed to double-submit cookie validation
        return true;
    }

    private String readCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void writeForbidden(HttpServletRequest request, HttpServletResponse response, String message)
            throws IOException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(
                Instant.now(),
                HttpStatus.FORBIDDEN.value(),
                HttpStatus.FORBIDDEN.getReasonPhrase(),
                message,
                request.getRequestURI(),
                Map.of()
        ));
    }
}
