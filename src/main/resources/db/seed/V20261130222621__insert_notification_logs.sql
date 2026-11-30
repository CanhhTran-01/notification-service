-- Sinh 7.875 dòng lịch sử sau khi nạp thông báo mẫu, giữ đúng trạng thái cuối cùng.
-- Mỗi lần thất bại đi từ PROCESSING về PENDING hoặc FAILED; lần thử tiếp qua RETRYING.
-- UNKNOWN chỉ dùng minh họa bộ lọc, chưa có lịch sử chuyển trạng thái.
INSERT INTO notification_logs (id, notification_id, old_status, new_status, message, created_at)
WITH
seed_notifications AS (
    SELECT * FROM notifications WHERE event_id LIKE 'demo-seed-%'
),
attempts AS (
    SELECT 1 AS attempt_no
    UNION ALL SELECT 2
    UNION ALL SELECT 3
),
log_entries AS (
    -- Dòng đầu tiên ghi nhận thông báo mới hoặc bản nháp chuẩn bị lên lịch.
    SELECT id AS notification_id, 0 AS step_no, 'UNKNOWN' AS old_status,
           CASE WHEN status = 'DRAFT' OR (status = 'PENDING' AND retry_count = 0)
                THEN 'DRAFT' ELSE 'PENDING' END AS new_status,
           'Tạo thông báo mẫu để minh họa lịch sử xử lý.' AS message,
           created_at
    FROM seed_notifications
    WHERE status <> 'UNKNOWN'

    UNION ALL

    -- Lên lịch gửi ở tương lai, chưa xử lý ngay trong lần khởi động đầu tiên.
    SELECT id, 1, 'DRAFT', 'PENDING', 'Đã lên lịch gửi thông báo mẫu.',
           TIMESTAMPADD(SECOND, 5, created_at)
    FROM seed_notifications
    WHERE status = 'PENDING' AND retry_count = 0

    UNION ALL

    -- Bắt đầu xử lý lần đầu hoặc một lần thử lại.
    SELECT n.id, a.attempt_no * 10 + 1,
           CASE WHEN a.attempt_no = 1 THEN 'PENDING' ELSE 'RETRYING' END,
           'PROCESSING', CONCAT('Bắt đầu xử lý lần ', a.attempt_no, ' (mô phỏng).'),
           TIMESTAMPADD(SECOND, (a.attempt_no - 1) * 180 + 10, n.created_at)
    FROM seed_notifications n
    JOIN attempts a ON a.attempt_no <= CASE
        WHEN n.status IN ('FAILED', 'PENDING') THEN n.retry_count ELSE 1 END
    WHERE n.status IN ('SENT', 'PROCESSING', 'FAILED', 'PENDING', 'RETRYING')

    UNION ALL

    -- Thành công chỉ là trạng thái mẫu trong MySQL, không xác nhận có gửi thật qua SMTP.
    SELECT id, 12, 'PROCESSING', 'SENT',
           CASE channel
               WHEN 'EMAIL' THEN 'Mô phỏng gửi email thành công; seed không gọi SMTP.'
               WHEN 'IN_APP' THEN 'Đã tạo lịch sử IN_APP mẫu; seed không phát SSE.'
               ELSE 'Mô phỏng gửi PUSH thành công.'
           END,
           sent_at
    FROM seed_notifications
    WHERE status = 'SENT'

    UNION ALL

    -- Thất bại tạm thời tiếp tục chờ; lần cuối hết lượt chuyển sang FAILED.
    SELECT n.id, a.attempt_no * 10 + 2, 'PROCESSING',
           CASE WHEN n.status = 'FAILED' AND a.attempt_no = n.retry_count THEN 'FAILED' ELSE 'PENDING' END,
           CASE WHEN n.status = 'FAILED' AND a.attempt_no = n.retry_count
                THEN 'Đã đạt mức retry tối đa sau ba lần gửi mô phỏng thất bại.'
                ELSE CONCAT('Lần gửi mô phỏng ', a.attempt_no, ' thất bại; chờ lần thử tiếp theo.') END,
           TIMESTAMPADD(SECOND, (a.attempt_no - 1) * 180 + 20, n.created_at)
    FROM seed_notifications n
    JOIN attempts a ON a.attempt_no <= n.retry_count
    WHERE n.status IN ('FAILED', 'PENDING', 'RETRYING')

    UNION ALL

    -- Chuyển sang RETRYING trước các lần xử lý thứ hai và thứ ba.
    SELECT n.id, a.attempt_no * 10, 'PENDING', 'RETRYING',
           CONCAT('Lấy thông báo mẫu ra để thử lần ', a.attempt_no, '.'),
           TIMESTAMPADD(SECOND, (a.attempt_no - 1) * 180, n.created_at)
    FROM seed_notifications n
    JOIN attempts a ON a.attempt_no >= 2 AND a.attempt_no <= n.retry_count
    WHERE n.status IN ('FAILED', 'PENDING')

    UNION ALL

    -- Giữ lại mẫu RETRYING để quan sát trên trang quản trị.
    SELECT id, 20, 'PENDING', 'RETRYING', 'Bản ghi mẫu đang chờ bắt đầu lần thử lại.',
           TIMESTAMPADD(SECOND, 1, next_retry_time)
    FROM seed_notifications
    WHERE status = 'RETRYING'

    UNION ALL

    -- Mẫu đã hủy phục vụ hiển thị và lọc trạng thái.
    SELECT id, 1, 'PENDING', 'CANCELLED', 'Thông báo mẫu đã được hủy trước khi gửi.',
           TIMESTAMPADD(MINUTE, 1, created_at)
    FROM seed_notifications
    WHERE status = 'CANCELLED'
)
SELECT CONCAT('44444444-4444-4444-4444-',
              LPAD(CAST(RIGHT(notification_id, 12) AS UNSIGNED) * 100 + step_no, 12, '0')),
       notification_id, old_status, new_status, message, created_at
FROM log_entries;
