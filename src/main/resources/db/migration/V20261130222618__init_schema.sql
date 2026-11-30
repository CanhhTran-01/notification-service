-- Khởi tạo schema hiện hành cho database mới; dữ liệu mẫu nằm riêng trong db/seed.
-- Dùng utf8mb4 để lưu đầy đủ nội dung và comment tiếng Việt.

-- Lưu mẫu thông báo theo loại sự kiện và kênh gửi.
CREATE TABLE notification_templates (
    id VARCHAR(36) PRIMARY KEY,
    template_code VARCHAR(50) NOT NULL,
    channel VARCHAR(50) NOT NULL,
    subject_template TEXT NOT NULL,
    body_template TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6),
    UNIQUE KEY uk_template_channel (template_code, channel)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Lưu bộ đếm giới hạn tần suất theo người nhận, kênh, nguồn và loại sự kiện.
CREATE TABLE rate_limit_records (
    id VARCHAR(36) PRIMARY KEY,
    recipient_id VARCHAR(255) NOT NULL,
    channel VARCHAR(50) NOT NULL,
    event_type VARCHAR(50),
    source VARCHAR(50),
    window_end DATETIME(6) NOT NULL,
    send_count INT NOT NULL DEFAULT 1,
    last_send_at DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_rate_limit (recipient_id, channel, source, event_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Lưu thông báo, trạng thái đọc, lịch gửi và thời điểm thử lại.
-- Một sự kiện chỉ tạo tối đa một thông báo cho mỗi kênh.
CREATE TABLE notifications (
    id VARCHAR(36) PRIMARY KEY,
    source VARCHAR(50) NOT NULL,
    recipient_id VARCHAR(255),
    recipient_contact VARCHAR(255) NOT NULL,
    channel VARCHAR(50) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    payload JSON,
    max_retries INT NOT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    error_message TEXT,
    event_id VARCHAR(255) NOT NULL,
    scheduled_at DATETIME(6),
    sent_at DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at DATETIME(6),
    next_retry_time DATETIME(6),
    UNIQUE KEY uk_event_channel (event_id, channel),
    -- Hỗ trợ hộp thông báo ưu tiên chưa đọc và phân trang theo thời điểm tạo.
    KEY idx_notifications_inbox (recipient_id, channel, status, is_read, created_at DESC, id DESC),
    -- Hỗ trợ danh sách và bộ lọc thời gian của trang quản trị.
    KEY idx_notifications_created_at (created_at DESC, id DESC)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Lưu lịch sử chuyển trạng thái, tự xóa khi thông báo tương ứng bị xóa.
CREATE TABLE notification_logs (
    id VARCHAR(36) PRIMARY KEY,
    notification_id VARCHAR(36) NOT NULL,
    old_status VARCHAR(50) NOT NULL,
    new_status VARCHAR(50) NOT NULL,
    message VARCHAR(255) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_log_notification FOREIGN KEY (notification_id) REFERENCES notifications (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Lưu sự kiện từ hàng đợi lỗi để quản trị viên tra cứu và phát lại.
CREATE TABLE dead_letter_events (
    id VARCHAR(36) PRIMARY KEY,
    queue_name VARCHAR(255) NOT NULL,
    payload TEXT,
    error_reason TEXT,
    retry_count INT NOT NULL DEFAULT 0,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
