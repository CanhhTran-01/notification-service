package com.notificationservice.repository;

import com.notificationservice.entity.NotificationLog;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, UUID> {
    List<NotificationLog> findByNotificationIdOrderByCreatedAtAscIdAsc(UUID notificationId);
}
