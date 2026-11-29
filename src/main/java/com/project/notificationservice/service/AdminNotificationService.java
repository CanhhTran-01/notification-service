package com.project.notificationservice.service;

import com.project.notificationservice.request.CreateNotificationRequest;
import com.project.notificationservice.request.NotificationSearchRequest;
import com.project.notificationservice.request.ScheduleNotificationRequest;
import com.project.notificationservice.request.UpdateFailedNotificationRequest;
import com.project.notificationservice.response.DeadLetterEventResponse;
import com.project.notificationservice.response.NotificationLogResponse;
import com.project.notificationservice.response.NotificationResponse;
import com.project.notificationservice.response.NotificationStatsResponse;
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
