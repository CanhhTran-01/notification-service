package com.notificationservice.repository;

import com.notificationservice.entity.NotificationTemplate;
import com.notificationservice.enums.Channel;
import com.notificationservice.enums.EventType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, UUID> {
    // EmailSender query theo eventType(template_code) + channel để lấy đúng template
    Optional<NotificationTemplate> findByTemplateCodeAndChannelAndIsActiveTrue(EventType templateCode, Channel channel);
}
