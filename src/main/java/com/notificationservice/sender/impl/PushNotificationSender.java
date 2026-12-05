package com.notificationservice.sender.impl;

import com.notificationservice.entity.Notification;
import com.notificationservice.enums.Channel;
import com.notificationservice.sender.NotificationSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PushNotificationSender implements NotificationSender {

    @Override
    public Channel getChannel() {
        return Channel.PUSH;
    }

    @Override
    public void send(Notification notification) {
        // TODO: integrate with FCM (Firebase)
        log.info("send PUSH to {} with PAYLOAD {}", notification.getRecipientContact(), notification.getPayload());
    }
}
