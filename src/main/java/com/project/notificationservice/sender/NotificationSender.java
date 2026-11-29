package com.project.notificationservice.sender;

import com.project.notificationservice.entity.Notification;
import com.project.notificationservice.enums.Channel;

public interface NotificationSender {
    Channel getChannel();

    void send(Notification notification);
}
