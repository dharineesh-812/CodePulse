package com.codepulse.auth.security;

import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.exception.ApiErrorResponse;
import com.codepulse.auth.token.TokenHashUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Protects /internal/** endpoints using a dedicated service credential header.
 * Fails closed when INTERNAL_SERVICE_KEY is not configured or does not match.
 * Never logs the service credential.
 */
@Component
public class InternalServiceKeyFilter extends OncePerRequestFilter {

    public static final String SERVICE_KEY_HEADER = "X-Internal-Service-Key";
    public static final String INTERNAL_SERVICE_AUTHORITY = "ROLE_INTERNAL_SERVICE";

    private final AuthProperties authProperties;
    private final ObjectMapper objectMapper;

    public InternalServiceKeyFilter(AuthProperties authProperties, ObjectMapper objectMapper) {
        this.authProperties = authProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri == null || !uri.startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String expectedKey = authProperties.internalServiceKey();
        String suppliedKey = request.getHeader(SERVICE_KEY_HEADER);

        if (expectedKey == null || expectedKey.isBlank()
                || suppliedKey == null || suppliedKey.isBlank()
                || !TokenHashUtil.constantTimeEquals(expectedKey, suppliedKey)) {
            writeUnauthorized(request, response);
            return;
        }

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                "internal-service",
                null,
                List.of(new SimpleGrantedAuthority(INTERNAL_SERVICE_AUTHORITY))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(
                Instant.now(),
                HttpStatus.UNAUTHORIZED.value(),
                HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                "Invalid or missing internal service credentials",
                request.getRequestURI(),
                Map.of()
        ));
    }
}
