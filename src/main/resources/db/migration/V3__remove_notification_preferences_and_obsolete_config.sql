-- Channel selection belongs to the calling service.
DROP TABLE notification_preferences;

-- Remove configuration for channels and sources that are no longer supported.
DELETE FROM notification_templates
WHERE channel = 'SMS';

DELETE FROM rate_limit_records
WHERE channel = 'SMS'
   OR source IN ('ECOMMERCE_SERVICE', 'CHAT_SERVICE', 'SOCIAL_MEDIA_SERVICE', 'NOTIFICATION_SERVICE');
