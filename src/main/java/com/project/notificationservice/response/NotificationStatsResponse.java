package com.project.notificationservice.response;

import com.project.notificationservice.enums.Channel;
import com.project.notificationservice.enums.NotificationStatus;
import com.project.notificationservice.enums.ServiceSource;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationStatsResponse {
    private long totalNotifications;
    private Map<NotificationStatus, Long> byStatus;
    private Map<Channel, Long> byChannel;
    private Map<ServiceSource, Long> bySource;
}
