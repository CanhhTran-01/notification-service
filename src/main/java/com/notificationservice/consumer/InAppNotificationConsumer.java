package com.notificationservice.consumer;

import com.notificationservice.config.RabbitMQConfig;
import com.notificationservice.entity.Notification;
import com.notificationservice.enums.Channel;
import com.notificationservice.event.NotificationEvent;
import com.notificationservice.exception.RateLimitingException;
import com.notificationservice.properties.RetryProperties;
import com.notificationservice.service.NotificationProcessorService;
import com.notificationservice.service.RateLimitingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class InAppNotificationConsumer {
    private final NotificationProcessorService notificationProcessorService;
    private final RateLimitingService rateLimitingService;
    private final RetryProperties retryProperties;

    @RabbitListener(queues = RabbitMQConfig.INAPP_QUEUE, containerFactory = "inAppListenerContainerFactory")
    public void consume(NotificationEvent event) {
        try {
            // 1. Rate-limiting
            rateLimitingService.rateLimiting(
                    event.getRecipient().getUserId(), Channel.IN_APP, event.getEventType(), event.getSource());
            // 2. Build notification
            Notification notification = Notification.builder()
                    .eventId(event.getEventId())
                    .source(event.getSource())
                    .eventType(event.getEventType())
                    .recipientId(event.getRecipient().getUserId())
                    .recipientContact(event.getRecipient().getContactByChannel(Channel.IN_APP))
                    .channel(Channel.IN_APP)
                    .payload(event.getPayload())
                    .maxRetries(retryProperties.getMaxRetries())
                    .build();
            // 2. Send
            notificationProcessorService.sendInApp(notification);
        } catch (RateLimitingException exception) {
            // Không trace bất kì message nào rơi vào đây, chỉ log
            log.warn(
                    "Rate limit triggered: recipientId={}, channel={}, eventId={}, cause={}",
                    event.getRecipient().getUserId(),
                    Channel.IN_APP,
                    event.getEventId(),
                    exception.getMessage());
        }
    }
}
