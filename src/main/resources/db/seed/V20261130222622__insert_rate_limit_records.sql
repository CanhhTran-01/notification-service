-- Sinh 315 bộ đếm: 21 người nhận x 3 kênh x 5 nhóm khóa giới hạn.
-- Khóa đúng ba lớp mà RateLimitingServiceImpl tra cứu: loại sự kiện, nguồn, tổng theo kênh.
-- Toàn bộ cửa sổ đã hết hạn, lần gửi cuối cách đây hai giờ để không chặn phiên demo mới.
SET @seed_now = CURRENT_TIMESTAMP(6);

INSERT INTO rate_limit_records (
    id, recipient_id, channel, event_type, source, window_end, send_count, last_send_at, created_at
)
WITH
recipients AS (
    SELECT DISTINCT recipient_id FROM notifications WHERE event_id LIKE 'demo-seed-%'
),
channels AS (
    SELECT 1 AS channel_no, 'EMAIL' AS channel, 5 AS max_count
    UNION ALL SELECT 2, 'IN_APP', 3
    UNION ALL SELECT 3, 'PUSH', 10
),
patterns AS (
    SELECT 1 AS pattern_no, 'WELCOME' AS event_type, 'GLOBAL' AS source
    UNION ALL SELECT 2, 'EXAM_SCORE_UPDATED', 'GLOBAL'
    UNION ALL SELECT 3, 'GLOBAL', 'IDENTITY_SERVICE'
    UNION ALL SELECT 4, 'GLOBAL', 'EDUHUB_SERVICE'
    UNION ALL SELECT 5, 'GLOBAL', 'GLOBAL'
),
seed_counters AS (
    SELECT r.recipient_id, c.channel, c.max_count, p.event_type, p.source,
           ROW_NUMBER() OVER (ORDER BY r.recipient_id, c.channel_no, p.pattern_no) AS counter_no
    FROM recipients r
    CROSS JOIN channels c
    CROSS JOIN patterns p
)
SELECT CONCAT('55555555-5555-5555-5555-', LPAD(counter_no, 12, '0')),
       recipient_id, channel, event_type, source,
       TIMESTAMPADD(HOUR, -1, @seed_now), MOD(counter_no - 1, max_count) + 1,
       TIMESTAMPADD(HOUR, -2, @seed_now), TIMESTAMPADD(HOUR, -3, @seed_now)
FROM seed_counters;
