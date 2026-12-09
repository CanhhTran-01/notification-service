package com.notificationservice.sender.impl;

import com.notificationservice.entity.Notification;
import com.notificationservice.enums.Channel;
import com.notificationservice.enums.EventType;
import com.notificationservice.exception.BaseException;
import com.notificationservice.exception.ErrorCode;
import com.notificationservice.sender.NotificationSender;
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
    private final JavaMailSender mailSender;
    private final SpringTemplateEngine emailTemplateEngine;
    private final MailProperties mailProperties;

    @Override
    public Channel getChannel() {
        return Channel.EMAIL;
    }

    @Override
    public void send(Notification notification) {
        try {
            EventType eventType = notification.getEventType();
            String templateName =
                    switch (eventType) {
                        case WELCOME -> "welcome";
                        case PASSWORD_RESET -> "reset-password";
                        case ACADEMIC_WARNING -> "academic-warning";
                        default -> "notification";
                    };
            String subjectTemplate = "subjects/" + templateName + ".txt";
            String bodyTemplate = "email/" + templateName + ".html";
            if (!new ClassPathResource("templates/" + subjectTemplate).exists()
                    || !new ClassPathResource("templates/" + bodyTemplate).exists()) {
                throw new BaseException(ErrorCode.TEMPLATE_NOT_FOUND);
            }

            Context context = new Context();
            context.setVariables(notification.getPayload());
            context.setVariable("emailEventType", eventType.name());
            context.removeVariable("emailBodyFragment");
            String subject = emailTemplateEngine
                    .process(subjectTemplate, context)
                    .strip()
                    .replace('\r', ' ')
                    .replace('\n', ' ');
            context.setVariable("emailSubject", subject);
            String htmlContent = emailTemplateEngine.process(bodyTemplate, context);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailProperties.getUsername());
            helper.setTo(notification.getRecipientContact());
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            mailSender.send(message);
            log.info("Email sent successfully to: {}", notification.getRecipientContact());
        } catch (BaseException exception) {
            log.error("Failed to send email with error: {}", exception.getMessage());
            throw exception;
        } catch (Exception exception) {
            log.error("Failed to send email to {}: {}", notification.getRecipientContact(), exception.getMessage());
            throw new BaseException(ErrorCode.EMAIL_SERVICE_ERROR);
        }
    }
}
