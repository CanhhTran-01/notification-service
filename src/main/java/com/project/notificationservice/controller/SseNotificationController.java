package com.project.notificationservice.controller;

import com.project.notificationservice.service.SseEmitterService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
public class SseNotificationController {
    private final SseEmitterService sseEmitterService;

    // widget mở kết nối realtime để nhận IN_APP sau khi commit; dùng lịch sử và badge để đồng bộ khi reconnect
    @GetMapping("/notifications/stream/subscribe/{recipientId}")
    public SseEmitter subscribe(@PathVariable String recipientId) {
        return sseEmitterService.subscribe(recipientId);
    }
}
