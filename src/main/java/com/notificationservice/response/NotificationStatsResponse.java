package com.notificationservice.response;

import com.notificationservice.enums.Channel;
import com.notificationservice.enums.NotificationStatus;
import com.notificationservice.enums.ServiceSource;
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
