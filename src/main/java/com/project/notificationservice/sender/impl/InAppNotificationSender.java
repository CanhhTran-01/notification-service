package com.project.notificationservice.sender.impl;

import com.project.notificationservice.entity.Notification;
import com.project.notificationservice.enums.Channel;
import com.project.notificationservice.event.InAppNotificationSentEvent;
import com.project.notificationservice.sender.NotificationSender;
import com.project.notificationservice.service.SseEmitterService;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class InAppNotificationSender implements NotificationSender {
    private final SseEmitterService sseEmitterService;

    @Override
    public Channel getChannel() {
        return Channel.IN_APP;
    }

    @Override
    public void send(Notification notification) {
        Map<String, Object> ssePayload = new LinkedHashMap<>();
        ssePayload.put("id", notification.getId());
        ssePayload.put("eventType", notification.getEventType());
        ssePayload.put("payload", notification.getPayload());
        ssePayload.put("createdAt", notification.getCreatedAt());
        ssePayload.put("sentAt", notification.getSentAt());
        ssePayload.put("isRead", notification.isRead());
        ssePayload.put("readAt", notification.getReadAt());
        sseEmitterService.sendToUser(notification.getRecipientId(), ssePayload);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onNotificationSent(InAppNotificationSentEvent event) {
        try {
            send(event.getNotification());
        } catch (RuntimeException exception) {
            // hộp thông báo đã commit; lỗi realtime không đổi SENT hoặc tạo lượt retry gửi trùng.
            log.warn(
                    "SSE delivery failed for notificationId={}",
                    event.getNotification().getId(),
                    exception);
        }
    }
}
