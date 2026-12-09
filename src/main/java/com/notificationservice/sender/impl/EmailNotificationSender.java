package com.notificationservice.sender.impl;

import com.notificationservice.entity.Notification;
import com.notificationservice.enums.Channel;
import com.notificationservice.enums.EventType;
import com.notificationservice.exception.BaseException;
import com.notificationservice.exception.ErrorCode;
import com.notificationservice.sender.NotificationSender;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailNotificationSender implements NotificationSender {
    private static final String TEMPLATE_ROOT = "templates/";
    private static final String SUBJECT_DIR = "subjects/";
    private static final String BODY_DIR = "email/";

    private final JavaMailSender mailSender;
    private final MailProperties mailProperties;
    private final SpringTemplateEngine emailTemplateEngine;

    @Override
    public Channel getChannel() {
        return Channel.EMAIL;
    }

    @Override
    public void send(Notification notification) {
        try {
            EventType eventType = notification.getEventType();
            String templateName = resolveTemplateName(eventType);
            String subjectTemplate = SUBJECT_DIR + templateName + ".txt";
            String bodyTemplate = BODY_DIR + templateName + ".html";
            validateTemplatesExist(subjectTemplate, bodyTemplate);

            Context context = buildContext(notification, eventType);
            String subject = renderSubject(subjectTemplate, context);
            context.setVariable("emailSubject", subject);
            String htmlContent = emailTemplateEngine.process(bodyTemplate, context);

            deliver(notification.getRecipientContact(), subject, htmlContent);
            log.info("Email sent successfully to: {}", notification.getRecipientContact());
        } catch (BaseException exception) {
            log.error("Failed to send email with error: {}", exception.getMessage());
            throw exception;
        } catch (Exception exception) {
            log.error("Failed to send email to {}: {}", notification.getRecipientContact(), exception.getMessage());
            throw new BaseException(ErrorCode.EMAIL_SERVICE_ERROR);
        }
    }

    private String resolveTemplateName(EventType eventType) {
        return switch (eventType) {
            case WELCOME -> "welcome";
            case PASSWORD_RESET -> "reset-password";
            case ACADEMIC_WARNING -> "academic-warning";
            default -> "notification";
        };
    }

    private void validateTemplatesExist(String... templates) {
        for (String template : templates) {
            if (!new ClassPathResource(TEMPLATE_ROOT + template).exists()) {
                throw new BaseException(ErrorCode.TEMPLATE_NOT_FOUND);
            }
        }
    }

    private Context buildContext(Notification notification, EventType eventType) {
        Context context = new Context();
        context.setVariables(notification.getPayload());
        context.setVariable("emailEventType", eventType.name());
        context.removeVariable("emailBodyFragment");
        return context;
    }

    private String renderSubject(String subjectTemplate, Context context) {
        return emailTemplateEngine
                .process(subjectTemplate, context)
                .strip()
                .replace('\r', ' ')
                .replace('\n', ' ');
    }

    private void deliver(String recipient, String subject, String htmlContent) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(mailProperties.getUsername());
        helper.setTo(recipient);
        helper.setSubject(subject);
        helper.setText(htmlContent, true);
        mailSender.send(message);
    }
}
