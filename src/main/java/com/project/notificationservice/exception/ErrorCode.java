package com.project.notificationservice.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {
    // 1xxx - General Errors
    UNEXPECTED_ERROR(1000, "Lỗi hệ thống", HttpStatus.INTERNAL_SERVER_ERROR),
    VALIDATION_ERROR(1001, "Dữ liệu đầu vào không hợp lệ", HttpStatus.BAD_REQUEST),
    INVALID_NOTIFICATION_EVENT(1002, "Dữ liệu event từ Dead Letter không hợp lệ để replay", HttpStatus.BAD_REQUEST),
    SYSTEM_BUSY(1003, "Hệ thống đang bận, vui lòng thử lại sau", HttpStatus.SERVICE_UNAVAILABLE),

    // 2xxx - Notification Errors
    UNSUPPORTED_CHANNEL(2001, "Kênh không hỗ trợ", HttpStatus.BAD_REQUEST),
    NOTIFICATION_NOT_FOUND(2002, "Không tìm thấy notification", HttpStatus.NOT_FOUND),
    TEMPLATE_NOT_FOUND(2003, "Không tìm thấy template tương ứng", HttpStatus.NOT_FOUND),
    DEAD_LETTER_NOT_FOUND(2005, "Không tìm thấy dead letter", HttpStatus.NOT_FOUND),
    REQUEST_TOO_FREQUENT(2006, "Thao tác quá nhanh, vui lòng không spam!", HttpStatus.TOO_MANY_REQUESTS),
    MESSAGE_LIMIT_EXCEEDED(2007, "Vượt quá giới hạn gửi tin!", HttpStatus.TOO_MANY_REQUESTS),
    INVALID_DEAD_LETTER_PAYLOAD(
            2008, "Không đọc được payload dead-letter; kiểm tra JSON và các giá trị enum", HttpStatus.BAD_REQUEST),
    NOTIFICATION_DRAFT_ALREADY_EXISTS(2009, "Đã tồn tại thông báo với eventId và kênh này", HttpStatus.CONFLICT),
    NOTIFICATION_STATUS_NOT_SCHEDULABLE(
            2012, "Chỉ có thể lên lịch thông báo ở trạng thái DRAFT hoặc PENDING", HttpStatus.CONFLICT),
    NOTIFICATION_SCHEDULED_TIME_INVALID(
            2010, "Thời điểm gửi phải từ hiện tại trở đi theo đồng hồ máy chủ", HttpStatus.BAD_REQUEST),

    // 3xxx - External Service Errors
    EMAIL_SERVICE_ERROR(3000, "Lỗi khi gửi email", HttpStatus.SERVICE_UNAVAILABLE),
    PUSH_SERVICE_ERROR(3002, "Lỗi khi gửi push notification", HttpStatus.SERVICE_UNAVAILABLE),

    // 4xxx — Message Broker Errors
    MESSAGE_BROKER_ERROR(4000, "Lỗi khi gửi message", HttpStatus.SERVICE_UNAVAILABLE);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;
}
