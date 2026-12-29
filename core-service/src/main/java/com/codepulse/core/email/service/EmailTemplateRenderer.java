package com.codepulse.core.email.service;

import com.codepulse.core.integration.common.HtmlSanitizer;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.question.entity.DailyQuestion;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class EmailTemplateRenderer {

    public record RenderedEmail(String subject, String htmlBody, String textBody) {
    }

    private final TemplateEngine templateEngine;
    private final HtmlSanitizer htmlSanitizer;

    public EmailTemplateRenderer(TemplateEngine templateEngine, HtmlSanitizer htmlSanitizer) {
        this.templateEngine = templateEngine;
        this.htmlSanitizer = htmlSanitizer;
    }

    public RenderedEmail render(DailyQuestion question, String unsubscribeUrl) {
        String date = question.getQuestionDate().toString();
        boolean isLeetCode = question.getPlatform() == QuestionPlatform.LEETCODE;

        String subject = isLeetCode
                ? "CodePulse | LeetCode Daily Challenge | " + date
                : "CodePulse | GFG Problem of the Day | " + date;

        Context ctx = new Context();
        ctx.setVariable("subject", subject);
        ctx.setVariable("challengeDate", date);
        ctx.setVariable("title", question.getTitle());
        ctx.setVariable("difficulty", question.getDifficulty().name());
        ctx.setVariable("sanitizedSummary", htmlSanitizer.sanitize(question.getProblemHtml()));
        ctx.setVariable("examples", question.getExamples());
        ctx.setVariable("constraints", question.getConstraints());
        ctx.setVariable("expectedTimeComplexity", question.getExpectedTimeComplexity());
        ctx.setVariable("expectedAuxiliarySpaceComplexity", question.getExpectedAuxiliarySpaceComplexity());
        ctx.setVariable("problemUrl", question.getProblemUrl());
        ctx.setVariable("unsubscribeUrl", unsubscribeUrl);

        String htmlTemplate = isLeetCode ? "email/leetcode-daily" : "email/gfg-daily";
        String htmlBody = templateEngine.process(htmlTemplate, ctx);
        String textBody = buildPlainText(question, date, unsubscribeUrl);
        return new RenderedEmail(subject, htmlBody, textBody);
    }

    private String buildPlainText(DailyQuestion q, String date, String unsubscribeUrl) {
        String label = q.getPlatform() == QuestionPlatform.LEETCODE
                ? "LeetCode Daily Challenge"
                : "GFG Problem of the Day";
        StringBuilder sb = new StringBuilder();
        sb.append("CodePulse | ").append(label).append(" | ").append(date).append("\n\n");
        sb.append("Problem: ").append(q.getTitle()).append("\n");
        sb.append("Difficulty: ").append(q.getDifficulty().name()).append("\n");
        if (q.getExpectedTimeComplexity() != null) {
            sb.append("Expected Time Complexity: ").append(q.getExpectedTimeComplexity()).append("\n");
        }
        if (q.getExpectedAuxiliarySpaceComplexity() != null) {
            sb.append("Expected Auxiliary Space: ").append(q.getExpectedAuxiliarySpaceComplexity()).append("\n");
        }
        if (q.getExamples() != null) {
            sb.append("\nExamples:\n").append(q.getExamples()).append("\n");
        }
        if (q.getConstraints() != null) {
            sb.append("\nConstraints:\n").append(q.getConstraints()).append("\n");
        }
        sb.append("\nSolve Problem: ").append(q.getProblemUrl()).append("\n\n");
        sb.append("Unsubscribe: ").append(unsubscribeUrl).append("\n");
        return sb.toString();
    }
}
