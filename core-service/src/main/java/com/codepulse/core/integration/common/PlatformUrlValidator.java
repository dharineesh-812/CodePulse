package com.codepulse.core.integration.common;

import java.net.URI;
import java.util.Locale;

/**
 * Validates external problem URLs strictly against expected platform domains over HTTPS.
 */
public final class PlatformUrlValidator {

    private PlatformUrlValidator() {
    }

    public static String validateAndNormalize(QuestionPlatform platform, String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new ExternalApiException("INVALID_PROBLEM_URL", "Problem URL is missing", false, null);
        }
        String candidate = rawUrl.trim();
        if (candidate.startsWith("/")) {
            candidate = platform == QuestionPlatform.LEETCODE
                    ? "https://leetcode.com" + candidate
                    : "https://www.geeksforgeeks.org" + candidate;
        }
        URI uri;
        try {
            uri = URI.create(candidate);
        } catch (IllegalArgumentException ex) {
            throw new ExternalApiException("INVALID_PROBLEM_URL", "Problem URL is malformed", false, null, ex);
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null || uri.getHost() == null) {
            throw new ExternalApiException("INVALID_PROBLEM_URL", "Problem URL must use safe HTTPS", false, null);
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        boolean allowed = switch (platform) {
            case LEETCODE -> host.equals("leetcode.com") || host.endsWith(".leetcode.com");
            case GEEKSFORGEEKS -> host.equals("geeksforgeeks.org") || host.endsWith(".geeksforgeeks.org");
        };
        if (!allowed) {
            throw new ExternalApiException("INVALID_PROBLEM_URL", "Problem URL host is not allowed for " + platform, false, null);
        }
        return uri.toString();
    }
}
