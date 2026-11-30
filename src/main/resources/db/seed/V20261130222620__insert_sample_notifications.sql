-- Sinh 2.520 thông báo: 21 người nhận x 40 sự kiện x 3 kênh.
-- Người nhận gồm user-001 đến user-020 và demo-user; mỗi người có 120 bản ghi.
-- Mỗi người có 28 IN_APP/SENT: 14 chưa đọc và 14 đã đọc, đủ phân trang lịch sử.
-- Các kênh của cùng một sự kiện dùng chung event_id nhưng có id riêng.
-- Mọi dữ liệu đều là mô phỏng; thao tác seed không gửi EMAIL, PUSH hoặc phát SSE.
SET @seed_now = CURRENT_TIMESTAMP(6);

INSERT INTO notifications (
    id, source, recipient_id, recipient_contact, channel, event_type,
    status, payload, max_retries, retry_count, error_message, event_id,
    scheduled_at, sent_at, created_at, is_read, read_at, next_retry_time
)
WITH RECURSIVE
recipient_numbers AS (
    SELECT 1 AS recipient_no
    UNION ALL
    SELECT recipient_no + 1 FROM recipient_numbers WHERE recipient_no < 21
),
event_numbers AS (
    SELECT 1 AS event_no
    UNION ALL
    SELECT event_no + 1 FROM event_numbers WHERE event_no < 40
),
channels AS (
    SELECT 1 AS channel_no, 'EMAIL' AS channel
    UNION ALL SELECT 2, 'IN_APP'
    UNION ALL SELECT 3, 'PUSH'
),
-- Chỉ dùng enum hiện hành và gắn nguồn phù hợp với nội dung sự kiện.
event_types AS (
    SELECT 1 AS type_no, 'GLOBAL' AS event_type, 'GLOBAL' AS source,
           'Thông báo chung' AS title, 'Bạn có thông tin mới cần xem trong hệ thống.' AS message
    UNION ALL SELECT 2, 'WELCOME', 'IDENTITY_SERVICE',
           'Chào mừng thành viên mới', 'Tài khoản của bạn đã sẵn sàng để sử dụng.'
    UNION ALL SELECT 3, 'EMAIL_VERIFICATION', 'IDENTITY_SERVICE',
           'Xác minh địa chỉ email', 'Vui lòng xác minh email để hoàn tất đăng ký tài khoản.'
    UNION ALL SELECT 4, 'PASSWORD_RESET', 'IDENTITY_SERVICE',
           'Yêu cầu đặt lại mật khẩu', 'Hệ thống đã tiếp nhận yêu cầu đặt lại mật khẩu của bạn.'
    UNION ALL SELECT 5, 'PASSWORD_CHANGED', 'IDENTITY_SERVICE',
           'Đổi mật khẩu thành công', 'Mật khẩu vừa được thay đổi. Hãy liên hệ hỗ trợ nếu không phải bạn thực hiện.'
    UNION ALL SELECT 6, 'ACCOUNT_LOCKED', 'IDENTITY_SERVICE',
           'Tài khoản tạm thời bị khóa', 'Vui lòng liên hệ bộ phận hỗ trợ để xác minh quyền sở hữu tài khoản.'
    UNION ALL SELECT 7, 'ACCOUNT_UNLOCKED', 'IDENTITY_SERVICE',
           'Tài khoản đã được mở khóa', 'Bạn có thể đăng nhập và tiếp tục sử dụng các chức năng của hệ thống.'
    UNION ALL SELECT 8, 'NEW_DEVICE_LOGIN', 'IDENTITY_SERVICE',
           'Đăng nhập trên thiết bị mới', 'Hãy kiểm tra hoạt động đăng nhập mới nhất để bảo vệ tài khoản.'
    UNION ALL SELECT 9, 'OTP', 'IDENTITY_SERVICE',
           'Mã xác thực một lần', 'Mã xác thực có hiệu lực trong 5 phút. Không chia sẻ mã cho người khác.'
    UNION ALL SELECT 10, 'ACCOUNT_DELETED', 'IDENTITY_SERVICE',
           'Hoàn tất yêu cầu xóa tài khoản', 'Yêu cầu xóa tài khoản đã được xử lý theo xác nhận của bạn.'
    UNION ALL SELECT 11, 'SYSTEM_ANNOUNCEMENT', 'GLOBAL',
           'Cập nhật chức năng mới', 'Trang học tập đã bổ sung bộ lọc khóa học và giao diện lịch học mới.'
    UNION ALL SELECT 12, 'MAINTENANCE_NOTICE', 'GLOBAL',
           'Lịch bảo trì định kỳ', 'Một số chức năng có thể tạm gián đoạn trong thời gian bảo trì.'
    UNION ALL SELECT 13, 'ADMISSION_UPDATE', 'EDUHUB_SERVICE',
           'Hồ sơ tuyển sinh có cập nhật', 'Hồ sơ đã được tiếp nhận. Vui lòng theo dõi các bước tiếp theo.'
    UNION ALL SELECT 14, 'COURSE_REGISTRATION_OPEN', 'EDUHUB_SERVICE',
           'Mở đăng ký học phần', 'Bạn có thể chọn học phần và kiểm tra điều kiện tiên quyết trên cổng học tập.'
    UNION ALL SELECT 15, 'EXAM_SCORE_UPDATED', 'EDUHUB_SERVICE',
           'Điểm thi đã được cập nhật', 'Kết quả học phần đã có. Vui lòng xem chi tiết trên trang học tập.'
    UNION ALL SELECT 16, 'ACADEMIC_WARNING', 'EDUHUB_SERVICE',
           'Nhắc nhở tình hình học tập', 'Vui lòng liên hệ cố vấn học tập để được hỗ trợ kế hoạch học kỳ tiếp theo.'
),
sample_notifications AS (
    SELECT r.recipient_no, e.event_no, c.channel,
           (r.recipient_no - 1) * 120 + (e.event_no - 1) * 3 + c.channel_no AS notification_no,
           CASE WHEN r.recipient_no = 21 THEN 'demo-user'
                ELSE CONCAT('user-', LPAD(r.recipient_no, 3, '0')) END AS recipient_id,
           t.source, t.event_type, t.title, t.message,
           CASE
               WHEN e.event_no <= 28 THEN 'SENT'
               WHEN e.event_no <= 32 THEN 'PENDING'
               WHEN e.event_no <= 34 THEN 'FAILED'
               WHEN e.event_no <= 36 THEN 'DRAFT'
               WHEN e.event_no = 37 THEN 'PROCESSING'
               WHEN e.event_no = 38 THEN 'RETRYING'
               WHEN e.event_no = 39 THEN 'CANCELLED'
               ELSE 'UNKNOWN'
           END AS status,
           -- Trải dữ liệu trong 40 ngày, có các kênh trùng thời điểm để kiểm tra thứ tự theo id.
           TIMESTAMPADD(MINUTE, -((e.event_no - 1) * 1440 + r.recipient_no * 7), @seed_now) AS created_at
    FROM recipient_numbers r
    CROSS JOIN event_numbers e
    CROSS JOIN channels c
    JOIN event_types t ON t.type_no = MOD(e.event_no - 1, 16) + 1
)
SELECT CONCAT('33333333-3333-3333-3333-', LPAD(notification_no, 12, '0')),
       source, recipient_id,
       CASE channel
           WHEN 'EMAIL' THEN CONCAT(recipient_id, '@example.test')
           WHEN 'IN_APP' THEN recipient_id
           ELSE CONCAT('demo-device-', recipient_id)
       END,
       channel, event_type, status,
       -- Có đủ biến cho mọi mẫu EMAIL và nội dung tiếng Việt cho widget IN_APP.
       JSON_OBJECT(
           'name', CASE WHEN recipient_no = 21 THEN 'Người dùng demo'
                        ELSE CONCAT('Học viên ', LPAD(recipient_no, 3, '0')) END,
           'title', title,
           'message', CONCAT(message, ' (Thông báo mẫu số ', LPAD(event_no, 2, '0'), '.)'),
           'code', CONCAT('DEMO', LPAD(recipient_no * 100 + event_no, 4, '0')),
           'otp', LPAD(100000 + recipient_no * 100 + event_no, 6, '0'),
           'verificationUrl', CONCAT('https://demo.example.test/xac-thuc?token=', recipient_id, '-', event_no),
           'resetUrl', CONCAT('https://demo.example.test/dat-lai-mat-khau?token=', recipient_id, '-', event_no),
           'deviceName', 'Trình duyệt Chrome trên máy tính demo',
           'ipAddress', CONCAT('192.0.2.', recipient_no),
           'lockReason', 'Đăng nhập sai mật khẩu nhiều lần',
           'maintenanceStart', DATE_FORMAT(TIMESTAMPADD(DAY, 7, @seed_now), '%Y-%m-%dT%H:%i:%s'),
           'maintenanceEnd', DATE_FORMAT(TIMESTAMPADD(HOUR, 170, @seed_now), '%Y-%m-%dT%H:%i:%s'),
           'admissionStatus', 'Đã tiếp nhận hồ sơ',
           'semester', 'Học kỳ demo',
           'courseId', CONCAT('course-', LPAD(MOD(event_no - 1, 6) + 1, 3, '0')),
           'courseName', ELT(MOD(event_no - 1, 6) + 1, 'Lập trình Java', 'Cơ sở dữ liệu',
                             'Mạng máy tính', 'Kiến trúc phần mềm', 'Tiếng Anh chuyên ngành', 'Kỹ năng học tập'),
           'score', CAST(6 + MOD(recipient_no + event_no, 41) / 10 AS DECIMAL(3, 1)),
           'action', CASE
               WHEN event_type IN ('COURSE_REGISTRATION_OPEN', 'EXAM_SCORE_UPDATED', 'ACADEMIC_WARNING')
                   THEN JSON_OBJECT('type', 'OPEN_COURSE', 'params', JSON_OBJECT(
                       'courseId', CONCAT('course-', LPAD(MOD(event_no - 1, 6) + 1, 3, '0'))))
               ELSE JSON_OBJECT('type', 'OPEN_NOTIFICATION_CENTER', 'params', JSON_OBJECT())
           END
       ),
       3,
       CASE WHEN status = 'FAILED' THEN 3
            WHEN status = 'PENDING' AND event_no >= 31 THEN event_no - 30
            WHEN status = 'RETRYING' THEN 1 ELSE 0 END,
       CASE
           WHEN status = 'FAILED' THEN 'Đã đạt mức retry tối đa sau lỗi gửi mô phỏng; có thể thử lại từ trang quản trị.'
           WHEN status = 'PENDING' AND event_no >= 31 THEN 'Lỗi tạm thời trong lần gửi mô phỏng trước; đang chờ thử lại.'
           WHEN status = 'RETRYING' THEN 'Bản ghi minh họa đang được lấy ra để thử lại.'
           ELSE NULL
       END,
       CONCAT('demo-seed-', recipient_id, '-', LPAD(event_no, 3, '0')),
       -- Sự kiện 29-30 có lịch gửi; 31-32 chờ thử lại, đều ở tương lai khi nạp seed.
       CASE WHEN status = 'PENDING' AND event_no <= 30
            THEN TIMESTAMPADD(DAY, event_no - 28, @seed_now) ELSE NULL END,
       CASE WHEN status = 'SENT' THEN TIMESTAMPADD(MINUTE, 1, created_at) ELSE NULL END,
       created_at,
       status = 'SENT' AND channel = 'IN_APP' AND MOD(event_no, 2) = 0,
       CASE WHEN status = 'SENT' AND channel = 'IN_APP' AND MOD(event_no, 2) = 0
            THEN TIMESTAMPADD(MINUTE, 2, created_at) ELSE NULL END,
       CASE WHEN status = 'PENDING' THEN TIMESTAMPADD(DAY, event_no - 28, @seed_now)
            WHEN status = 'RETRYING' THEN TIMESTAMPADD(MINUTE, -1, @seed_now)
            ELSE NULL END
FROM sample_notifications;
