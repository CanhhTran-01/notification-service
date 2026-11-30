-- Keep notification IDs, event/channel idempotency keys, payloads and audit history.
-- Retired services have no equivalent in the current service taxonomy.
UPDATE notifications
SET source = 'GLOBAL'
WHERE source IN ('ECOMMERCE_SERVICE', 'CHAT_SERVICE', 'SOCIAL_MEDIA_SERVICE', 'NOTIFICATION_SERVICE');

UPDATE notifications
SET event_type = CASE event_type
    WHEN 'OTP_LOGIN' THEN 'OTP'
    WHEN 'ACCOUNT_VERIFIED' THEN 'EMAIL_VERIFICATION'
    WHEN 'ORDER_CONFIRMED' THEN 'GLOBAL'
END
WHERE event_type IN ('OTP_LOGIN', 'ACCOUNT_VERIFIED', 'ORDER_CONFIRMED');

-- Copy equivalent templates under the new names, keeping every legacy row and
-- preferring any current template already configured for the same channel.
INSERT INTO notification_templates (
    id, template_code, channel, subject_template, body_template, is_active, created_at
)
SELECT UUID(),
       CASE legacy.template_code
           WHEN 'OTP_LOGIN' THEN 'OTP'
           WHEN 'ACCOUNT_VERIFIED' THEN 'EMAIL_VERIFICATION'
       END,
       legacy.channel, legacy.subject_template, legacy.body_template, legacy.is_active, legacy.created_at
FROM notification_templates AS legacy
LEFT JOIN notification_templates AS current_template
    ON current_template.channel = legacy.channel
   AND current_template.template_code = CASE legacy.template_code
       WHEN 'OTP_LOGIN' THEN 'OTP'
       WHEN 'ACCOUNT_VERIFIED' THEN 'EMAIL_VERIFICATION'
   END
WHERE legacy.template_code IN ('OTP_LOGIN', 'ACCOUNT_VERIFIED')
  AND current_template.id IS NULL;

-- ORDER_CONFIRMED has no semantic replacement; its template is retained without
-- creating a generic GLOBAL template containing order-specific content.
-- Rate-limit rows with retired enum keys remain intact and are no longer selected
-- by the exact current-enum lookup; renamed keys start their own counters.
-- Raw dead-letter payloads remain unchanged for diagnosis. Old producer events
-- must be upgraded to the current contract before publishing or replaying.
