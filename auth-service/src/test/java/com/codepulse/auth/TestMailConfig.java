package com.codepulse.auth;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@TestConfiguration
public class TestMailConfig {

    @Bean
    @Primary
    public RecordingMailSender recordingMailSender() {
        return new RecordingMailSender();
    }

    public static class RecordingMailSender extends JavaMailSenderImpl {
        private final List<SimpleMailMessage> sentMessages = new CopyOnWriteArrayList<>();

        @Override
        public void send(SimpleMailMessage simpleMessage) throws MailException {
            sentMessages.add(simpleMessage);
        }

        public List<SimpleMailMessage> getSentMessages() {
            return sentMessages;
        }

        public void clear() {
            sentMessages.clear();
        }
    }
}
