package com.project.notificationservice.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.notificationservice.enums.Channel;
import com.project.notificationservice.enums.EventType;
import com.project.notificationservice.enums.NotificationStatus;
import com.project.notificationservice.enums.ServiceSource;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.Setter;

@Data
@Builder
public class NotificationResponse {
    private UUID id;
    private EventType eventType;

    @Setter(AccessLevel.NONE)
    private boolean isRead;

    private Map<String, Object> payload;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;

    // admin fields
    private String eventId;
    private ServiceSource source;
    private String recipientId;
    private String recipientContact;
    private Channel channel;
    private NotificationStatus status;
    private String errorMessage;
    private Integer retryCount;
    private Integer maxRetries;
    private LocalDateTime scheduledAt;
    private LocalDateTime nextRetryTime;

    @JsonProperty("isRead")
    public boolean isRead() {
        return isRead;
    }

    // Giữ field JSON "read" của response cũ; FE mới dùng "isRead" thống nhất với SSE.
    @JsonProperty("read")
    public boolean getRead() {
        return isRead;
    }
}
