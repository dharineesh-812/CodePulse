package com.codepulse.core.integration.geeksforgeeks.mapper;

import com.codepulse.core.integration.common.ContentAvailability;
import com.codepulse.core.integration.common.ExternalApiException;
import com.codepulse.core.integration.common.HtmlSanitizer;
import com.codepulse.core.integration.common.NormalizedDailyQuestion;
import com.codepulse.core.integration.common.PlatformUrlValidator;
import com.codepulse.core.integration.common.QuestionDifficulty;
import com.codepulse.core.integration.common.QuestionPlatform;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts only permitted public metadata from GeeksforGeeks Problem of the Day HTML.
 * Defaults to METADATA_ONLY to respect copyright and Terms of Service.
 */
@Component
public class GeeksForGeeksMapper {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final Pattern DIFFICULTY_PATTERN =
            Pattern.compile("(?i)difficulty[\"']?\\s*[:=]\\s*[\"']?(School|Basic|Easy|Medium|Hard)[\"']?");
    private static final Pattern TIME_COMPLEXITY_PATTERN =
            Pattern.compile("(?i)expected\\s+time\\s+complexity\\s*[:\\-]\\s*(O\\([^)\\r\\n<]+?\\))");
    private static final Pattern SPACE_COMPLEXITY_PATTERN =
            Pattern.compile("(?i)expected\\s+auxiliary\\s+space\\s*[:\\-]\\s*(O\\([^)\\r\\n<]+?\\))");

    private final HtmlSanitizer htmlSanitizer;

    public GeeksForGeeksMapper(HtmlSanitizer htmlSanitizer) {
        this.htmlSanitizer = htmlSanitizer;
    }

    public NormalizedDailyQuestion mapPotdHtml(String rawHtml, LocalDate expectedDate) {
        if (rawHtml == null || rawHtml.isBlank()) {
            throw new ExternalApiException("INVALID_RESPONSE", "GeeksforGeeks HTML is empty", false, null);
        }

        Document doc = Jsoup.parse(rawHtml);
        String title = extractTitle(doc);
        if (title == null || title.isBlank()) {
            throw new ExternalApiException("INVALID_RESPONSE", "Could not extract GeeksforGeeks POTD title", false, null);
        }

        String rawUrl = extractCanonicalProblemUrl(doc);
        String validatedUrl = PlatformUrlValidator.validateAndNormalize(QuestionPlatform.GEEKSFORGEEKS, rawUrl);

        String originalDifficulty = matchFirstGroup(DIFFICULTY_PATTERN, rawHtml);
        QuestionDifficulty difficulty = QuestionDifficulty.normalize(originalDifficulty);

        String plainText = doc.text();
        String expectedTime = matchFirstGroup(TIME_COMPLEXITY_PATTERN, plainText);
        String expectedSpace = matchFirstGroup(SPACE_COMPLEXITY_PATTERN, plainText);

        // Sanitize optional permitted description metadata only (no full copyrighted problem statements).
        String metaDesc = metaContent(doc, "meta[property=og:description]", "meta[name=description]");
        String safeSummary = metaDesc == null ? null : htmlSanitizer.sanitize("<p>" + escapeHtml(metaDesc) + "</p>");

        ContentAvailability availability = safeSummary != null
                ? ContentAvailability.SUMMARY_AND_LINK
                : ContentAvailability.METADATA_ONLY;

        LocalDate challengeDate = expectedDate != null ? expectedDate : LocalDate.now(IST);

        return new NormalizedDailyQuestion(
                QuestionPlatform.GEEKSFORGEEKS,
                null,
                title,
                null,
                difficulty,
                originalDifficulty,
                safeSummary,
                null,
                null,
                expectedTime,
                expectedSpace,
                validatedUrl,
                challengeDate,
                "Asia/Kolkata",
                availability,
                List.of()
        );
    }

    private String extractTitle(Document doc) {
        String ogTitle = metaContent(doc, "meta[property=og:title]");
        if (ogTitle != null) {
            return cleanTitle(ogTitle);
        }
        Element h1 = doc.selectFirst("h1");
        if (h1 != null && !h1.text().isBlank()) {
            return cleanTitle(h1.text());
        }
        String docTitle = doc.title();
        return docTitle == null || docTitle.isBlank() ? null : cleanTitle(docTitle);
    }

    private String cleanTitle(String raw) {
        return raw.replace("| GeeksforGeeks", "")
                .replace("- GeeksforGeeks", "")
                .trim();
    }

    private String extractCanonicalProblemUrl(Document doc) {
        Element canonical = doc.selectFirst("link[rel=canonical]");
        if (canonical != null && canonical.hasAttr("href") && !canonical.attr("href").isBlank()) {
            return canonical.attr("href").trim();
        }
        String ogUrl = metaContent(doc, "meta[property=og:url]");
        if (ogUrl != null) {
            return ogUrl;
        }
        return "https://www.geeksforgeeks.org/problem-of-the-day";
    }

    private String metaContent(Document doc, String... selectors) {
        for (String selector : selectors) {
            Element el = doc.selectFirst(selector);
            if (el != null && el.hasAttr("content") && !el.attr("content").isBlank()) {
                return el.attr("content").trim();
            }
        }
        return null;
    }

    private String matchFirstGroup(Pattern pattern, String input) {
        if (input == null) {
            return null;
        }
        Matcher matcher = pattern.matcher(input);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
