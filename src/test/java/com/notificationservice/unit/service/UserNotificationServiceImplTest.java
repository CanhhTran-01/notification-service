package com.notificationservice.unit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.notificationservice.entity.Notification;
import com.notificationservice.enums.Channel;
import com.notificationservice.enums.EventType;
import com.notificationservice.enums.NotificationStatus;
import com.notificationservice.enums.ServiceSource;
import com.notificationservice.exception.BaseException;
import com.notificationservice.exception.ErrorCode;
import com.notificationservice.repository.NotificationRepository;
import com.notificationservice.response.NotificationResponse;
import com.notificationservice.service.impl.UserNotificationServiceImpl;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserNotificationServiceImpl - Unit Tests")
public class UserNotificationServiceImplTest {
    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private UserNotificationServiceImpl userNotificationService;

    private static final String RECIPIENT_ID = "user-123";
    private static final UUID NOTIFICATION_ID = UUID.randomUUID();

    private Notification notification1;
    private Notification notification2;

    @BeforeEach
    void setUp() {
        notification1 = Notification.builder()
                .id(NOTIFICATION_ID)
                .recipientId(RECIPIENT_ID)
                .recipientContact(RECIPIENT_ID)
                .channel(Channel.IN_APP)
                .eventType(EventType.ADMISSION_UPDATE)
                .source(ServiceSource.EDUHUB_SERVICE)
                .eventId("event-001")
                .status(NotificationStatus.SENT)
                .isRead(false)
                .payload(Map.of("applicationId", "APP-123"))
                .maxRetries(3)
                .sentAt(LocalDateTime.now().minusHours(1))
                .createdAt(LocalDateTime.now().minusHours(2))
                .build();

        notification2 = Notification.builder()
                .id(UUID.randomUUID())
                .recipientId(RECIPIENT_ID)
                .recipientContact(RECIPIENT_ID)
                .channel(Channel.IN_APP)
                .eventType(EventType.WELCOME)
                .source(ServiceSource.IDENTITY_SERVICE)
                .eventId("event-002")
                .status(NotificationStatus.SENT)
                .isRead(true)
                .payload(Map.of("message", "Welcome!"))
                .maxRetries(3)
                .sentAt(LocalDateTime.now().minusDays(1))
                .createdAt(LocalDateTime.now().minusDays(1))
                .readAt(LocalDateTime.now().minusHours(12))
                .build();
    }

    // =====================================================
    // 1. getHistory()
    // =====================================================
    @Nested
    @DisplayName("1. getHistory()")
    class GetHistoryTests {

        @Test
        @DisplayName("should return IN_APP/SENT history with unread notifications first")
        void should_returnPaginatedHistory() {
            // given
            Pageable pageable = PageRequest.of(0, 5, Sort.by("eventType"));
            Page<Notification> page = new PageImpl<>(List.of(notification1, notification2), pageable, 2);

            when(notificationRepository.findByRecipientIdAndChannelAndStatus(
                            eq(RECIPIENT_ID), eq(Channel.IN_APP), eq(NotificationStatus.SENT), any(Pageable.class)))
                    .thenReturn(page);

            // when
            Page<NotificationResponse> result = userNotificationService.getHistory(RECIPIENT_ID, null, pageable);

            // then
            assertThat(result.getTotalElements()).isEqualTo(2);
            assertThat(result.getContent()).hasSize(2);

            NotificationResponse first = result.getContent().getFirst();
            assertThat(first.getId()).isEqualTo(NOTIFICATION_ID);
            assertThat(first.getEventType()).isEqualTo(EventType.ADMISSION_UPDATE);
            assertThat(first.isRead()).isFalse();
            assertThat(first.getPayload()).containsEntry("applicationId", "APP-123");
            assertThat(first.getSentAt()).isNotNull();
            assertThat(first.getCreatedAt()).isNotNull();

            ArgumentCaptor<Pageable> pageCaptor = ArgumentCaptor.forClass(Pageable.class);
            verify(notificationRepository)
                    .findByRecipientIdAndChannelAndStatus(
                            eq(RECIPIENT_ID), eq(Channel.IN_APP), eq(NotificationStatus.SENT), pageCaptor.capture());
            assertThat(pageCaptor.getValue().getPageNumber()).isEqualTo(pageable.getPageNumber());
            assertThat(pageCaptor.getValue().getPageSize()).isEqualTo(pageable.getPageSize());
            assertThat(pageCaptor.getValue().getSort())
                    .containsExactly(Sort.Order.asc("isRead"), Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        @DisplayName("should filter IN_APP/SENT history by read state")
        void should_filterHistory_byReadState(boolean isRead) {
            Pageable pageable = PageRequest.of(0, 5);
            Notification notification = isRead ? notification2 : notification1;
            when(notificationRepository.findByRecipientIdAndChannelAndStatusAndIsRead(
                            eq(RECIPIENT_ID),
                            eq(Channel.IN_APP),
                            eq(NotificationStatus.SENT),
                            eq(isRead),
                            any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(notification), pageable, 1));

            Page<NotificationResponse> result = userNotificationService.getHistory(RECIPIENT_ID, isRead, pageable);

            assertThat(result.getContent()).singleElement().satisfies(response -> {
                assertThat(response.getId()).isEqualTo(notification.getId());
                assertThat(response.isRead()).isEqualTo(isRead);
                assertThat(response.getReadAt()).isEqualTo(notification.getReadAt());
            });
        }

        @Test
        @DisplayName("2. should return empty page when no history")
        void should_returnEmptyPage_when_noHistory() {
            // given
            Pageable pageable = PageRequest.of(0, 5);
            when(notificationRepository.findByRecipientIdAndChannelAndStatus(
                            eq(RECIPIENT_ID), eq(Channel.IN_APP), eq(NotificationStatus.SENT), any(Pageable.class)))
                    .thenReturn(Page.empty(pageable));

            // when
            Page<NotificationResponse> result = userNotificationService.getHistory(RECIPIENT_ID, null, pageable);

            // then
            assertThat(result.getTotalElements()).isZero();
            assertThat(result.getContent()).isEmpty();
        }
    }

    // =====================================================
    // 2. updateRead()
    // =====================================================
    @Nested
    @DisplayName("3. updateRead()")
    class UpdateReadTests {

        @Test
        @DisplayName("should mark the recipient's IN_APP/SENT notification as read")
        void should_markAsRead_successfully() {
            // given
            LocalDateTime before = LocalDateTime.now();
            when(notificationRepository.markAsRead(
                            eq(NOTIFICATION_ID),
                            eq(RECIPIENT_ID),
                            eq(Channel.IN_APP),
                            eq(NotificationStatus.SENT),
                            any(LocalDateTime.class)))
                    .thenReturn(1);

            // when
            userNotificationService.updateRead(NOTIFICATION_ID.toString(), RECIPIENT_ID);

            // then
            ArgumentCaptor<LocalDateTime> readAtCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
            verify(notificationRepository)
                    .markAsRead(
                            eq(NOTIFICATION_ID),
                            eq(RECIPIENT_ID),
                            eq(Channel.IN_APP),
                            eq(NotificationStatus.SENT),
                            readAtCaptor.capture());
            assertThat(readAtCaptor.getValue()).isBetween(before, LocalDateTime.now());
            verify(notificationRepository, never())
                    .existsByIdAndRecipientIdAndChannelAndStatus(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should succeed when the notification is already read")
        void should_succeed_when_alreadyRead() {
            when(notificationRepository.existsByIdAndRecipientIdAndChannelAndStatus(
                            NOTIFICATION_ID, RECIPIENT_ID, Channel.IN_APP, NotificationStatus.SENT))
                    .thenReturn(true);

            assertThatNoException()
                    .isThrownBy(() -> userNotificationService.updateRead(NOTIFICATION_ID.toString(), RECIPIENT_ID));

            verify(notificationRepository)
                    .markAsRead(
                            eq(NOTIFICATION_ID),
                            eq(RECIPIENT_ID),
                            eq(Channel.IN_APP),
                            eq(NotificationStatus.SENT),
                            any(LocalDateTime.class));
        }

        @Test
        @DisplayName("4. should throw NOTIFICATION_NOT_FOUND when notification does not exist")
        void should_throw_when_notificationNotFound() {
            // given
            when(notificationRepository.existsByIdAndRecipientIdAndChannelAndStatus(
                            NOTIFICATION_ID, RECIPIENT_ID, Channel.IN_APP, NotificationStatus.SENT))
                    .thenReturn(false);

            // when + then
            assertThatThrownBy(() -> userNotificationService.updateRead(NOTIFICATION_ID.toString(), RECIPIENT_ID))
                    .isInstanceOf(BaseException.class)
                    .satisfies(ex -> {
                        BaseException be = (BaseException) ex;
                        assertThat(be.getErrorCode()).isEqualTo(ErrorCode.NOTIFICATION_NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("5. should throw NOTIFICATION_NOT_FOUND when recipientId does not match")
        void should_throw_when_recipientIdNotMatch() {
            // given - không có IN_APP/SENT thuộc recipientId được truyền vào
            when(notificationRepository.existsByIdAndRecipientIdAndChannelAndStatus(
                            NOTIFICATION_ID, "other-user", Channel.IN_APP, NotificationStatus.SENT))
                    .thenReturn(false);

            // when + then
            assertThatThrownBy(() -> userNotificationService.updateRead(NOTIFICATION_ID.toString(), "other-user"))
                    .isInstanceOf(BaseException.class)
                    .satisfies(ex -> {
                        BaseException be = (BaseException) ex;
                        assertThat(be.getErrorCode()).isEqualTo(ErrorCode.NOTIFICATION_NOT_FOUND);
                    });
        }
    }

    @Test
    @DisplayName("readAll() - should mark only the recipient's IN_APP/SENT notifications as read")
    void should_markAllAsRead() {
        userNotificationService.readAll(RECIPIENT_ID);

        verify(notificationRepository)
                .markAllAsRead(
                        eq(RECIPIENT_ID), eq(Channel.IN_APP), eq(NotificationStatus.SENT), any(LocalDateTime.class));
    }

    // =====================================================
    // 3. countNotReadNotification()
    // =====================================================
    @Nested
    @DisplayName("6. countNotReadNotification()")
    class CountNotReadTests {

        @Test
        @DisplayName("should return correct unread count")
        void should_returnCorrectUnreadCount() {
            // given
            when(notificationRepository.countByRecipientIdAndChannelAndStatusAndIsReadFalse(
                            RECIPIENT_ID, Channel.IN_APP, NotificationStatus.SENT))
                    .thenReturn(5L);

            // when
            Long count = userNotificationService.countNotReadNotification(RECIPIENT_ID);

            // then
            assertThat(count).isEqualTo(5L);
        }

        @Test
        @DisplayName("7. should return 0 when no unread notification")
        void should_returnZero_when_noUnread() {
            // given
            when(notificationRepository.countByRecipientIdAndChannelAndStatusAndIsReadFalse(
                            RECIPIENT_ID, Channel.IN_APP, NotificationStatus.SENT))
                    .thenReturn(0L);

            // when
            Long count = userNotificationService.countNotReadNotification(RECIPIENT_ID);

            // then
            assertThat(count).isZero();
        }
    }
}
