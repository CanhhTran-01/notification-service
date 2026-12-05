package com.notificationservice.sender;

import com.notificationservice.entity.Notification;
import com.notificationservice.enums.Channel;

public interface NotificationSender {
    Channel getChannel();

    void send(Notification notification);
}
