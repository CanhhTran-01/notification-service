package com.project.notificationservice.controller;

import com.project.notificationservice.event.NotificationEvent;
import com.project.notificationservice.publisher.RabbitNotificationPublisher;
import com.project.notificationservice.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/external-service")
public class NotificationPublisherController {
    private final RabbitNotificationPublisher rabbitNotificationPublisher;

    // service khác yêu cầu gửi thông báo theo channels; HTTP 202 là tiếp nhận publish, kết quả xử lý đến sau
    @PostMapping("/notifications/publish")
    public ResponseEntity<?> publish(@RequestBody @Valid NotificationEvent event) {
        rabbitNotificationPublisher.dispatch(event);
        return ResponseEntity.accepted().body(ApiResponse.success("Published successfully"));
    }

    // service khác publish event vào nhánh external cho EMAIL/PUSH
    @PostMapping("/notifications/publish-email")
    public ResponseEntity<?> publishEmail(@RequestBody @Valid NotificationEvent event) {
        // validate tại tầng controller trước khi publish message cho broker
        rabbitNotificationPublisher.publish(event); // EMAIL-PUSH
        return ResponseEntity.accepted().body(ApiResponse.success("Published successfully"));
    }

    // service khác publish event vào nhánh IN_APP để lưu hộp thông báo và phát SSE
    @PostMapping("/notifications/publish-inapp")
    public ResponseEntity<?> publishInApp(@RequestBody @Valid NotificationEvent event) {
        rabbitNotificationPublisher.publishInApp(event); // IN_APP
        return ResponseEntity.accepted().body(ApiResponse.success("Published successfully"));
    }
}
