package com.notificationservice.event;

import com.notificationservice.entity.Notification;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class InAppNotificationSentEvent {
    private final Notification notification;
}
