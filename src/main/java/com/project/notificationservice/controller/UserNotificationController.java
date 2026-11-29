package com.project.notificationservice.controller;

import com.project.notificationservice.response.ApiResponse;
import com.project.notificationservice.service.UserNotificationService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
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

    // TODO: tích hợp Spring Security, lấy userId trong JWT làm recipientId
    //  Hiện tại tin tưởng client truyền recipientId — có rủi ro IDOR, chấp nhận tạm thời cho bản demo hiện tại

    // user lấy lịch sử thông báo IN_APP/SENT; ưu tiên chưa đọc, hỗ trợ lọc và phân trang
    @GetMapping("/notifications/{recipientId}")
    public ResponseEntity<?> getNotificationHistory(
            @PathVariable String recipientId,
            @RequestParam(required = false) Boolean isRead,
            @RequestParam(defaultValue = "0") @Min(0) int pageNumber,
            @RequestParam(defaultValue = "5") @Min(1) @Max(100) int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        var apiResponse = ApiResponse.success(userNotificationService.getHistory(recipientId, isRead, pageable));
        return ResponseEntity.ok(apiResponse);
    }

    // user đánh dấu một IN_APP/SENT của mình đã đọc; gọi lại vẫn giữ thời điểm đọc đầu tiên
    @PutMapping("/notifications/{notificationId}/{recipientId}/read")
    public ResponseEntity<?> updateRead(@PathVariable UUID notificationId, @PathVariable String recipientId) {
        userNotificationService.updateRead(notificationId.toString(), recipientId);
        return ResponseEntity.noContent().build();
    }

    // user đánh dấu tất cả IN_APP/SENT chưa đọc, bao gồm cả thông báo chưa tải lên giao diện
    @PutMapping("/notifications/{recipientId}/read-all")
    public ResponseEntity<?> readAll(@PathVariable String recipientId) {
        userNotificationService.readAll(recipientId);
        return ResponseEntity.noContent().build();
    }

    // user lấy số IN_APP/SENT chưa đọc để hiển thị badge trên icon chuông
    @GetMapping("/notifications/{recipientId}/unread-count")
    public ResponseEntity<?> count(@PathVariable String recipientId) {
        var apiResponse = ApiResponse.success(userNotificationService.countNotReadNotification(recipientId));
        return ResponseEntity.ok(apiResponse);
    }
}
