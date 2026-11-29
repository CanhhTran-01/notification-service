package com.project.notificationservice.repository;

import com.project.notificationservice.entity.Notification;
import com.project.notificationservice.enums.Channel;
import com.project.notificationservice.enums.NotificationStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, UUID>, JpaSpecificationExecutor<Notification> {

    Page<Notification> findByStatusOrderByCreatedAtDesc(NotificationStatus status, Pageable pageable);

    boolean existsByEventIdAndChannel(String eventId, Channel channel);

    List<Notification> findByStatusAndRetryCountLessThanAndNextRetryTimeBefore(
            NotificationStatus status, int maxRetries, LocalDateTime time);

    Optional<Notification> findByIdAndStatus(UUID id, NotificationStatus status);

    Page<Notification> findByRecipientIdAndChannelAndStatus(
            String recipientId, Channel channel, NotificationStatus status, Pageable pageable);

    Page<Notification> findByRecipientIdAndChannelAndStatusAndIsRead(
            String recipientId, Channel channel, NotificationStatus status, boolean isRead, Pageable pageable);

    boolean existsByIdAndRecipientIdAndChannelAndStatus(
            UUID id, String recipientId, Channel channel, NotificationStatus status);

    long countByRecipientIdAndChannelAndStatusAndIsReadFalse(
            String recipientId, Channel channel, NotificationStatus status);

    // Cập nhật có điều kiện để giữ readAt của lần đọc đầu tiên, kể cả khi hai request chạy đồng thời.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            """
            update Notification n set n.isRead = true, n.readAt = :readAt
            where n.id = :id and n.recipientId = :recipientId
              and n.channel = :channel and n.status = :status and n.isRead = false
            """)
    int markAsRead(
            @Param("id") UUID id,
            @Param("recipientId") String recipientId,
            @Param("channel") Channel channel,
            @Param("status") NotificationStatus status,
            @Param("readAt") LocalDateTime readAt);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            """
            update Notification n set n.isRead = true, n.readAt = :readAt
            where n.recipientId = :recipientId and n.channel = :channel
              and n.status = :status and n.isRead = false
            """)
    int markAllAsRead(
            @Param("recipientId") String recipientId,
            @Param("channel") Channel channel,
            @Param("status") NotificationStatus status,
            @Param("readAt") LocalDateTime readAt);
}
