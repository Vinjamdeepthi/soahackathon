package com.recruitment.common.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Reusable SMTP email sender backed by Spring Boot's JavaMailSender.
 * Never exposes SMTP credentials in logs and handles delivery errors gracefully
 * so database transactions are not rolled back by transient email failures.
 */
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String fromEmail;

    public EmailService(JavaMailSender mailSender, String fromEmail) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail == null ? "" : fromEmail.trim();
    }

    public boolean sendEmail(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            log.warn("Skipping email '{}': recipient email address is missing.", subject);
            return false;
        }
        if (mailSender == null) {
            log.warn("Skipping email '{}' to {}: JavaMailSender bean is unavailable.", subject, to);
            return false;
        }
        if (fromEmail.isBlank()) {
            log.warn("Skipping email '{}' to {}: EMAIL_NAME sender address is not configured.", subject, to);
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to.trim());
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email '{}' sent successfully to {}.", subject, to.trim());
            return true;
        } catch (Exception ex) {
            log.error("Failed to send email '{}' to {}: {}", subject, to.trim(), ex.getMessage());
            return false;
        }
    }
}
