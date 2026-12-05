package com.notificationservice.service;

import com.notificationservice.request.CreateNotificationRequest;
import com.notificationservice.request.NotificationSearchRequest;
import com.notificationservice.request.ScheduleNotificationRequest;
import com.notificationservice.request.UpdateFailedNotificationRequest;
import com.notificationservice.response.DeadLetterEventResponse;
import com.notificationservice.response.NotificationLogResponse;
import com.notificationservice.response.NotificationResponse;
import com.notificationservice.response.NotificationStatsResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminNotificationService {
    Page<NotificationResponse> searchNotifications(NotificationSearchRequest criteria, Pageable pageable);

    NotificationResponse getNotification(UUID id);

    List<NotificationLogResponse> getNotificationLogs(UUID id);

    NotificationStatsResponse getStats(NotificationSearchRequest criteria);

    void retry(String messageId);

    void replay(String messageId, String queueName);

    Page<NotificationResponse> getFailedNotifications(Pageable pageable);

    public Page<DeadLetterEventResponse> searchDeadLetterEvents(Boolean resolved, String queueName, Pageable pageable);

    NotificationResponse createDraft(CreateNotificationRequest request);

    NotificationResponse schedule(String id, ScheduleNotificationRequest request);

    NotificationResponse updateFailed(String id, UpdateFailedNotificationRequest request);
}
