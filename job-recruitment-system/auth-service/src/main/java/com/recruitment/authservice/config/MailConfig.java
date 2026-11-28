package com.recruitment.authservice.config;

import com.recruitment.common.mail.EmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
public class MailConfig {

    @Bean
    public EmailService emailService(JavaMailSender mailSender,
                                     @Value("${spring.mail.username:}") String fromEmail) {
        return new EmailService(mailSender, fromEmail);
    }
}
