package com.project.notificationservice.controller;

import com.project.notificationservice.dto.ApiResponse;
import com.project.notificationservice.service.UserNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
public class UserNotificationController {

    private final UserNotificationService userNotificationService;

    // user query lịch sử notification (luôn cho kênh IN_APP)
    // Hiện tại tin tưởng client truyền recipientId — có rủi ro IDOR,
    // chấp nhận tạm thời cho scope demo project
    @GetMapping("/notifications/{recipientId}")
    public ResponseEntity<?> getNotificationHistory(
            @PathVariable String recipientId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "5") int pageSize) {

        Pageable pageable = PageRequest.of(pageNumber, pageSize);

        var apiResponse = ApiResponse.success(userNotificationService.getHistory(recipientId, pageable));
        return ResponseEntity.ok(apiResponse);
    }

    // user click vào thông báo để đọc -> update isRead
    // Hiện tại tin tưởng client truyền recipientId — rủi ro IDOR
    // chấp nhận tạm thời cho scope demo project
    @PutMapping("/notifications/{notificationId}/{recipientId}/read")
    public ResponseEntity<?> updateRead(@PathVariable String notificationId, @PathVariable String recipientId) {

        userNotificationService.updateRead(notificationId, recipientId);
        return ResponseEntity.noContent().build();
    }

    // Đếm số notification chưa đọc — hiển thị badge trên icon chuông/avatar
    // Hiện tại tin tưởng client truyền recipientId — có rủi ro IDOR,
    // chấp nhận tạm thời cho scope demo project
    @GetMapping("/notifications/{recipientId}/unread-count")
    public ResponseEntity<?> count(@PathVariable String recipientId) {

        var apiResponse = ApiResponse.success(userNotificationService.countNotReadNotification(recipientId));
        return ResponseEntity.ok(apiResponse);
    }
}
