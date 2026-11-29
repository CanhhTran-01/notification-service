package com.project.notificationservice.service;

import com.project.notificationservice.response.NotificationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserNotificationService {

    default Page<NotificationResponse> getHistory(String recipientId, Pageable pageable) {
        return getHistory(recipientId, null, pageable);
    }

    Page<NotificationResponse> getHistory(String recipientId, Boolean isRead, Pageable pageable);

    void updateRead(String notificationId, String recipientId);

    void readAll(String recipientId);

    Long countNotReadNotification(String recipientId);
}
