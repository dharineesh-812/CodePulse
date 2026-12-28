package com.codepulse.core.integration.common;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

/**
 * Sanitizes permitted external problem HTML fragments using a strict Jsoup safelist.
 * Removes scripts, event handlers, iframes, forms, tracking pixels, inline styles, and unsafe URLs.
 */
@Component
public class HtmlSanitizer {

    private static final Safelist PROBLEM_SAFELIST = new Safelist()
            .addTags("p", "h1", "h2", "h3", "h4", "h5", "h6",
                    "ul", "ol", "li", "code", "pre", "b", "strong",
                    "i", "em", "br", "table", "thead", "tbody", "tr", "th", "td", "a")
            .addAttributes("a", "href", "title")
            .addProtocols("a", "href", "https")
            .addEnforcedAttribute("a", "rel", "noopener noreferrer");

    public String sanitize(String rawHtml) {
        if (rawHtml == null || rawHtml.isBlank()) {
            return null;
        }
        String cleaned = Jsoup.clean(rawHtml, PROBLEM_SAFELIST).trim();
        return cleaned.isEmpty() ? null : cleaned;
    }
}
