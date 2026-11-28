package com.skillconnect.enrollment.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean enabled;
    private final String from;

    public EmailService(ObjectProvider<JavaMailSender> mailSender,
                        @Value("${app.mail.enabled}") boolean enabled,
                        @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    /** Runs in a background thread so a slow mail server never slows down the request. */
    @Async
    public void sendEnrollmentConfirmation(String to, String courseTitle, BigDecimal amount) {
        String subject = "Enrollment confirmed: " + courseTitle;
        String body = "Hi,\n\nYour enrollment in \"" + courseTitle + "\" is confirmed."
                + (amount != null && amount.signum() > 0 ? "\nAmount paid: Rs. " + amount : "\nThis course is free.")
                + "\n\nHappy learning!\nSkillConnect Pro";
        send(to, subject, body);
    }

    @Async
    public void sendCancellation(String to, String courseTitle, BigDecimal refunded) {
        String subject = "Enrollment cancelled: " + courseTitle;
        String body = "Hi,\n\nYour enrollment in \"" + courseTitle + "\" has been cancelled."
                + (refunded != null && refunded.signum() > 0
                ? "\nA refund of Rs. " + refunded + " has been issued."
                : "\nNo refund was issued for this cancellation.")
                + "\n\nYou can enrol again at any time.\nSkillConnect Pro";
        send(to, subject, body);
    }

    private void send(String to, String subject, String body) {
        if (!enabled) {
            log.info("[EMAIL - disabled, not sent] to={} | subject={}", to, subject);
            return;
        }
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("Mail is enabled but no JavaMailSender is configured; skipping email to {}", to);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
            log.info("Email sent to {}: {}", to, subject);
        } catch (Exception ex) {
            // Never fail the request because an email could not be sent
            log.error("Could not send email to {}: {}", to, ex.getMessage());
        }
    }
}