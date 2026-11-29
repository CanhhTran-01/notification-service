package com.project.notificationservice.controller;

import com.project.notificationservice.request.CreateNotificationRequest;
import com.project.notificationservice.request.NotificationSearchRequest;
import com.project.notificationservice.request.ScheduleNotificationRequest;
import com.project.notificationservice.request.UpdateFailedNotificationRequest;
import com.project.notificationservice.response.ApiResponse;
import com.project.notificationservice.service.AdminNotificationService;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AdminNotificationService adminNotificationService;

    // TODO: tích hợp Spring Security, lấy userId trong JWT làm recipientId
    //  Hiện tại tin tưởng client truyền recipientId — có rủi ro IDOR, chấp nhận tạm thời cho bản demo hiện tại

    // admin xem toàn bộ thông báo, lọc theo trạng thái/kênh/source/người nhận/event và khoảng thời gian tạo
    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<?>> searchNotifications(
            @Valid @ModelAttribute NotificationSearchRequest criteria,
            @RequestParam(defaultValue = "0") @Min(0) int pageNumber,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        return ResponseEntity.ok(ApiResponse.success(
                adminNotificationService.searchNotifications(criteria, PageRequest.of(pageNumber, pageSize))));
    }

    // admin xem chi tiết nội dung, nguồn phát, người nhận, trạng thái và lịch gửi/retry của một thông báo
    @GetMapping("/notifications/{id}")
    public ResponseEntity<ApiResponse<?>> getNotification(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(adminNotificationService.getNotification(id)));
    }

    // admin xem lịch sử chuyển trạng thái và lỗi của một thông báo, theo thời gian tăng dần
    @GetMapping("/notifications/{id}/logs")
    public ResponseEntity<ApiResponse<?>> getNotificationLogs(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(adminNotificationService.getNotificationLogs(id)));
    }

    // admin lấy số lượng theo trạng thái, kênh và source để dựng dashboard; bộ lọc giống danh sách, không phân trang
    @GetMapping("/notifications/stats")
    public ResponseEntity<ApiResponse<?>> getStats(@Valid @ModelAttribute NotificationSearchRequest criteria) {
        return ResponseEntity.ok(ApiResponse.success(adminNotificationService.getStats(criteria)));
    }

    // admin retry lại thông báo FAILED
    @PostMapping("/notifications/{id}/retry")
    public ResponseEntity<ApiResponse<?>> retryMessage(@PathVariable UUID id) {
        adminNotificationService.retry(id.toString());
        return ResponseEntity.noContent().build();
    }

    // admin replay lại thông báo từ DLQ
    @PostMapping("/dead-letter-events/{id}/replay")
    public ResponseEntity<ApiResponse<?>> replayMessage(@PathVariable UUID id, @RequestParam String queueName) {
        adminNotificationService.replay(id.toString(), queueName);
        return ResponseEntity.noContent().build();
    }

    // admin lấy các notifications FAILED
    @GetMapping("/notifications/failed")
    public ResponseEntity<ApiResponse<?>> getFailedNotifications(
            @RequestParam(defaultValue = "0") @Min(0) int pageNumber,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(ApiResponse.success(adminNotificationService.getFailedNotifications(pageable)));
    }

    // admin lấy các dead-letter events theo tiêu chí
    @GetMapping("/dead-letter-events")
    public ResponseEntity<ApiResponse<?>> searchDeadLetterEvents(
            @RequestParam(required = false) Boolean resolved,
            @RequestParam(required = false) String queueName,
            @RequestParam(defaultValue = "0") @Min(0) int pageNumber,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(
                ApiResponse.success(adminNotificationService.searchDeadLetterEvents(resolved, queueName, pageable)));
    }

    // admin tạo thông báo DRAFT
    @PostMapping("/notifications")
    public ResponseEntity<ApiResponse<?>> createDraft(@Valid @RequestBody CreateNotificationRequest request) {
        return ResponseEntity.ok(ApiResponse.success(adminNotificationService.createDraft(request)));
    }

    // admin lên lịch / cập nhật lịch
    @PostMapping("/notifications/{id}/schedule")
    public ResponseEntity<ApiResponse<?>> schedule(
            @PathVariable UUID id, @Valid @RequestBody ScheduleNotificationRequest request) {
        return ResponseEntity.ok(ApiResponse.success(adminNotificationService.schedule(id.toString(), request)));
    }

    // admin update thông báo FAILED trước khi retry
    @PutMapping("/notifications/{id}")
    public ResponseEntity<ApiResponse<?>> updateFailed(
            @PathVariable UUID id, @RequestBody UpdateFailedNotificationRequest request) {
        return ResponseEntity.ok(ApiResponse.success(adminNotificationService.updateFailed(id.toString(), request)));
    }
}
