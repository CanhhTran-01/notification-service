package com.notificationservice.service;

import com.notificationservice.enums.Channel;
import com.notificationservice.enums.EventType;
import com.notificationservice.enums.ServiceSource;

public interface RateLimitingService {
    void rateLimiting(String recipientId, Channel channel, EventType eventType, ServiceSource source);
}
