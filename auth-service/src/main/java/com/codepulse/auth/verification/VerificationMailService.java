package com.codepulse.auth.verification;

import com.codepulse.auth.config.AuthProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
public class VerificationMailService {

    private static final Logger log = LoggerFactory.getLogger(VerificationMailService.class);

    private final JavaMailSender mailSender;
    private final AuthProperties authProperties;

    public VerificationMailService(JavaMailSender mailSender, AuthProperties authProperties) {
        this.mailSender = mailSender;
        this.authProperties = authProperties;
    }

    public void sendVerificationEmail(String recipientEmail, String recipientName, String rawToken) {
        String link = buildLink("/verify-email", rawToken);
        String subject = "CodePulse | Verify Your Email Address";
        String body = """
                Hello %s,

                Please verify your CodePulse email address by opening the link below:
                %s

                If you did not create this account, you can safely ignore this email.
                """.formatted(recipientName, link);
        send(recipientEmail, subject, body, "verification");
    }

    public void sendPasswordResetEmail(String recipientEmail, String recipientName, String rawToken) {
        String link = buildLink("/reset-password", rawToken);
        String subject = "CodePulse | Password Reset Request";
        String body = """
                Hello %s,

                We received a request to reset your CodePulse password. Open the link below to choose a new password:
                %s

                If you did not request a password reset, you can safely ignore this email.
                """.formatted(recipientName, link);
        send(recipientEmail, subject, body, "password-reset");
    }

    private String buildLink(String path, String rawToken) {
        String base = authProperties.frontendUrl() == null ? "http://localhost:5173" : authProperties.frontendUrl();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path + "?token=" + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
    }

    private void send(String to, String subject, String body, String type) {
        if (!authProperties.mailEnabled()) {
            log.info("Auth mail delivery disabled; skipping {} email", type);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(authProperties.mailFrom());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (MailException ex) {
            log.warn("Failed to deliver {} email: {}", type, ex.getMessage());
        }
    }
}
