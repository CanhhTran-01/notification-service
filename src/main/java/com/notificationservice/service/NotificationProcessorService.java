package com.notificationservice.service;

import com.notificationservice.entity.Notification;

public interface NotificationProcessorService {
    void process(Notification notification);

    void sendExternal(Notification notification); // EMAIL-PUSH Channel dùng @Async

    void sendInApp(Notification notification); // IN_APP Channel dùng RabbitMQ concurrency
}
