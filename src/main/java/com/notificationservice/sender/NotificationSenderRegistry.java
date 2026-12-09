package com.notificationservice.sender;

import com.notificationservice.enums.Channel;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class NotificationSenderRegistry {
    private final Map<Channel, NotificationSender> senderMap;

    public NotificationSenderRegistry(List<NotificationSender> senders) {
        this.senderMap = senders.stream().collect(Collectors.toMap(NotificationSender::getChannel, sender -> sender));
    }

    public NotificationSender findByChannel(Channel channel) {
        return senderMap.get(channel);
    }
}
