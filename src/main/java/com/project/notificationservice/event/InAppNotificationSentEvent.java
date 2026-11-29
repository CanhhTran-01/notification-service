package com.project.notificationservice.event;

import com.project.notificationservice.entity.Notification;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class InAppNotificationSentEvent {
    private final Notification notification;
}
