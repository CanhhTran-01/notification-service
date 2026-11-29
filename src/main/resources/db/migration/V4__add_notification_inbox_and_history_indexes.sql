-- Support unread-first inbox pagination and admin history ordered by creation time.
CREATE INDEX idx_notifications_inbox
    ON notifications (recipient_id, channel, status, is_read, created_at DESC, id DESC);

CREATE INDEX idx_notifications_created_at
    ON notifications (created_at DESC, id DESC);
