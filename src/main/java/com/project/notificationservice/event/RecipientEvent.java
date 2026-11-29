package com.project.notificationservice.event;

import com.project.notificationservice.enums.Channel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecipientEvent {
    private String userId;
    private String email;
    private String deviceToken;

    // mapping channel ra contact tương ứng
    public String getContactByChannel(Channel channel) {
        return switch (channel) {
            case EMAIL -> this.email;
            case PUSH -> this.deviceToken;
            case IN_APP -> this.userId;
        };
    }
}
