package com.project.notificationservice.response;

import com.project.notificationservice.enums.NotificationStatus;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationLogResponse {
    private UUID id;
    private NotificationStatus oldStatus;
    private NotificationStatus newStatus;
    private String message;
    private LocalDateTime createdAt;
}
