package com.ims.notification.provider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class GmailSmtpEmailProvider
        implements EmailNotificationProvider {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromAddress;

    @Override
    public void send(
            String recipient,
            String subject,
            String body) {

        if (!StringUtils.hasText(recipient)) {
            throw new IllegalArgumentException(
                "Email recipient is required"
            );
        }

        if (!StringUtils.hasText(fromAddress)) {
            throw new IllegalStateException(
                "Gmail sender address is not configured"
            );
        }

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromAddress);
        message.setTo(recipient);

        message.setSubject(
            StringUtils.hasText(subject)
                ? subject
                : "Insurance Management System"
        );

        message.setText(body);

        mailSender.send(message);
    }
}