package com.project.notificationservice.event;

import com.project.notificationservice.enums.Channel;
import com.project.notificationservice.enums.EventType;
import com.project.notificationservice.enums.ServiceSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class NotificationEvent {
    @NotBlank
    private String eventId;

    private EventType eventType;
    private ServiceSource source;
    private LocalDateTime timestamp;

    @NotNull
    private RecipientEvent recipient;

    @NotEmpty
    private Set<Channel> channels;

    @NotNull
    private Map<String, Object> payload;
}
