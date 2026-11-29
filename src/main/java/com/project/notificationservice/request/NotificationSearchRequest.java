package com.project.notificationservice.request;

import com.project.notificationservice.enums.Channel;
import com.project.notificationservice.enums.NotificationStatus;
import com.project.notificationservice.enums.ServiceSource;
import jakarta.validation.constraints.AssertTrue;
import java.time.LocalDateTime;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class NotificationSearchRequest {
    private NotificationStatus status;
    private Channel channel;
    private ServiceSource source;
    private String recipientId;
    private String eventId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime from;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime to;

    @AssertTrue(message = "from phải nhỏ hơn to")
    public boolean isTimeRangeValid() {
        return from == null || to == null || from.isBefore(to);
    }
}
