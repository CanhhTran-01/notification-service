-- Sinh 60 sự kiện lỗi: 48 chưa xử lý và 12 đã xử lý.
-- 48 payload đúng hợp đồng; 6 JSON hỏng và 6 thiếu recipient để minh họa lỗi replay.
-- queue_name là hàng đợi gốc từ x-death, không phải tên hàng đợi DLQ trung tâm.
-- eventId dùng nhóm demo-dlq riêng để replay không bị trùng với thông báo đã seed trước đó.
SET @seed_now = CURRENT_TIMESTAMP(6);

INSERT INTO dead_letter_events (id, queue_name, payload, error_reason, retry_count, resolved, created_at)
WITH RECURSIVE
event_numbers AS (
    SELECT 1 AS event_no
    UNION ALL
    SELECT event_no + 1 FROM event_numbers WHERE event_no < 60
),
seed_events AS (
    SELECT e.event_no, n.recipient_id, n.event_type, n.source, n.payload,
           CONCAT('demo-dlq-', LPAD(e.event_no, 3, '0')) AS event_id,
           CASE WHEN MOD(e.event_no, 3) = 0 THEN 'notification.inapp.queue'
                ELSE 'notification.external.queue' END AS queue_name,
           TIMESTAMPADD(HOUR, -e.event_no, @seed_now) AS created_at
    FROM event_numbers e
    -- Chọn payload SENT của nhiều người nhận, luôn có đủ biến render EMAIL.
    JOIN notifications n ON n.id = CONCAT('33333333-3333-3333-3333-',
        LPAD(MOD(e.event_no - 1, 21) * 120 + MOD(e.event_no - 1, 28) * 3 + 1, 12, '0'))
)
SELECT CONCAT('66666666-6666-6666-6666-', LPAD(event_no, 12, '0')),
       queue_name,
       CASE
           -- Cố ý thiếu phần đóng JSON để API trả lỗi payload không đọc được.
           WHEN event_no BETWEEN 49 AND 54
               THEN CONCAT('{"eventId":"', event_id, '","channels":[')
           -- JSON hợp lệ nhưng thiếu người nhận để API trả lỗi hợp đồng sự kiện.
           WHEN event_no >= 55 THEN CAST(JSON_OBJECT(
               'eventId', event_id, 'eventType', event_type, 'source', source,
               'timestamp', DATE_FORMAT(TIMESTAMPADD(MINUTE, -5, created_at), '%Y-%m-%dT%H:%i:%s'),
               'channels', JSON_ARRAY('EMAIL'), 'payload', payload
           ) AS CHAR CHARACTER SET utf8mb4)
           ELSE CAST(JSON_OBJECT(
               'eventId', event_id, 'eventType', event_type, 'source', source,
               'timestamp', DATE_FORMAT(TIMESTAMPADD(MINUTE, -5, created_at), '%Y-%m-%dT%H:%i:%s'),
               'recipient', JSON_OBJECT(
                   'userId', recipient_id,
                   'email', CONCAT(recipient_id, '@example.test'),
                   'deviceToken', CONCAT('demo-device-', recipient_id)
               ),
               'channels', CASE WHEN queue_name = 'notification.inapp.queue' THEN JSON_ARRAY('IN_APP')
                                ELSE JSON_ARRAY('EMAIL', 'PUSH') END,
               'payload', payload
           ) AS CHAR CHARACTER SET utf8mb4)
       END,
       CASE
           WHEN event_no BETWEEN 49 AND 54 THEN 'Payload JSON bị cắt khi truyền (mẫu lỗi có chủ đích).'
           WHEN event_no >= 55 THEN 'Sự kiện thiếu trường recipient bắt buộc (mẫu lỗi có chủ đích).'
           WHEN queue_name = 'notification.inapp.queue' THEN 'Hết thời gian chờ khóa khi xử lý IN_APP (mô phỏng).'
           ELSE 'Không kết nối được dịch vụ gửi bên ngoài sau các lần thử (mô phỏng).'
       END,
       MOD(event_no - 1, 3) + 1,
       event_no BETWEEN 25 AND 36,
       created_at
FROM seed_events;
