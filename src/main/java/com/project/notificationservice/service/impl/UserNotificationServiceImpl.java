package com.project.notificationservice.service.impl;

import com.project.notificationservice.entity.Notification;
import com.project.notificationservice.enums.Channel;
import com.project.notificationservice.enums.NotificationStatus;
import com.project.notificationservice.exception.BaseException;
import com.project.notificationservice.exception.ErrorCode;
import com.project.notificationservice.repository.NotificationRepository;
import com.project.notificationservice.response.NotificationResponse;
import com.project.notificationservice.service.UserNotificationService;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserNotificationServiceImpl implements UserNotificationService {
    private final NotificationRepository notificationRepository;

    @Override
    public Page<NotificationResponse> getHistory(String recipientId, Boolean isRead, Pageable pageable) {
        // Ưu tiên chưa đọc, mới nhất trong từng nhóm; ID cố định thứ tự khi trùng thời gian.
        Pageable sortedPage = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Order.asc("isRead"), Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Notification> pageList;
        if (isRead == null) {
            pageList = notificationRepository.findByRecipientIdAndChannelAndStatus(
                    recipientId, Channel.IN_APP, NotificationStatus.SENT, sortedPage);
        } else {
            pageList = notificationRepository.findByRecipientIdAndChannelAndStatusAndIsRead(
                    recipientId, Channel.IN_APP, NotificationStatus.SENT, isRead, sortedPage);
        }
        return pageList.map(this::toResponse);
    }

    @Override
    @Transactional
    public void updateRead(String notificationId, String recipientId) {
        UUID id = UUID.fromString(notificationId);
        int updated = notificationRepository.markAsRead(
                id, recipientId, Channel.IN_APP, NotificationStatus.SENT, LocalDateTime.now());
        if (updated == 0
                && !notificationRepository.existsByIdAndRecipientIdAndChannelAndStatus(
                        id, recipientId, Channel.IN_APP, NotificationStatus.SENT)) {
            throw new BaseException(ErrorCode.NOTIFICATION_NOT_FOUND);
        }
    }

    @Override
    @Transactional
    public void readAll(String recipientId) {
        notificationRepository.markAllAsRead(recipientId, Channel.IN_APP, NotificationStatus.SENT, LocalDateTime.now());
    }

    @Override
    public Long countNotReadNotification(String recipientId) {
        return notificationRepository.countByRecipientIdAndChannelAndStatusAndIsReadFalse(
                recipientId, Channel.IN_APP, NotificationStatus.SENT);
    }

    private NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .eventType(notification.getEventType())
                .isRead(notification.isRead())
                .payload(notification.getPayload())
                .sentAt(notification.getSentAt())
                .createdAt(notification.getCreatedAt())
                .readAt(notification.getReadAt())
                .build();
    }
}
