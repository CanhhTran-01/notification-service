package com.project.notificationservice.enums;

public enum EventType {
    // ===== Chung =====
    GLOBAL, // mặc định
    WELCOME,
    EMAIL_VERIFICATION,
    PASSWORD_RESET,
    PASSWORD_CHANGED,
    ACCOUNT_LOCKED,
    ACCOUNT_UNLOCKED,
    NEW_DEVICE_LOGIN, // cảnh báo đăng nhập thiết bị lạ
    OTP,
    ACCOUNT_DELETED,
    SYSTEM_ANNOUNCEMENT,
    MAINTENANCE_NOTICE,

    // ===== Edu Hub =====
    ADMISSION_UPDATE,
    COURSE_REGISTRATION_OPEN,
    EXAM_SCORE_UPDATED,
    ACADEMIC_WARNING
}
