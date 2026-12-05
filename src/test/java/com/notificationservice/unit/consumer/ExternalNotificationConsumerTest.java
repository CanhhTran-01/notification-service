package com.notificationservice.unit.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.notificationservice.consumer.ExternalNotificationConsumer;
import com.notificationservice.entity.Notification;
import com.notificationservice.enums.Channel;
import com.notificationservice.enums.EventType;
import com.notificationservice.enums.ServiceSource;
import com.notificationservice.event.NotificationEvent;
import com.notificationservice.event.RecipientEvent;
import com.notificationservice.exception.ErrorCode;
import com.notificationservice.exception.RateLimitingException;
import com.notificationservice.properties.RetryProperties;
import com.notificationservice.service.NotificationProcessorService;
import com.notificationservice.service.RateLimitingService;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExternalNotificationConsumer - Unit Tests")
public class ExternalNotificationConsumerTest {
    @Mock
    private NotificationProcessorService notificationProcessorService;

    @Mock
    private RateLimitingService rateLimitingService;

    @Mock
    private RetryProperties retryProperties;

    @InjectMocks
    private ExternalNotificationConsumer consumer;

    private NotificationEvent event;

    @BeforeEach
    void setUp() {
        RecipientEvent recipient = RecipientEvent.builder()
                .userId("user-123")
                .email("user@example.com")
                .deviceToken("device-token-abc")
                .build();

        event = NotificationEvent.builder()
                .eventId("event-001")
                .eventType(EventType.ADMISSION_UPDATE)
                .source(ServiceSource.EDUHUB_SERVICE)
                .recipient(recipient)
                .channels(Set.of(Channel.EMAIL, Channel.PUSH))
                .payload(Map.of("applicationId", "APP-123", "status", "ACCEPTED"))
                .build();

        lenient().when(retryProperties.getMaxRetries()).thenReturn(3);
    }

    // =====================================================
    // 1. Happy path - xử lý các channel do service gọi chỉ định
    // =====================================================
    @Test
    @DisplayName("1. should process all requested channels successfully")
    void should_processAllRequestedChannels() {
        // when
        consumer.consume(event);

        // then
        verify(rateLimitingService, times(2))
                .rateLimiting(
                        eq("user-123"),
                        any(Channel.class),
                        eq(EventType.ADMISSION_UPDATE),
                        eq(ServiceSource.EDUHUB_SERVICE));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationProcessorService, times(2)).sendExternal(captor.capture());

        assertThat(captor.getAllValues())
                .extracting(Notification::getChannel)
                .containsExactlyInAnyOrder(Channel.EMAIL, Channel.PUSH);

        // kiểm tra build notification đúng
        Notification emailNoti = captor.getAllValues().stream()
                .filter(n -> n.getChannel() == Channel.EMAIL)
                .findFirst()
                .orElseThrow();

        assertThat(emailNoti.getEventId()).isEqualTo("event-001");
        assertThat(emailNoti.getRecipientId()).isEqualTo("user-123");
        assertThat(emailNoti.getRecipientContact()).isEqualTo("user@example.com");
        assertThat(emailNoti.getMaxRetries()).isEqualTo(3);
        assertThat(emailNoti.getSource()).isEqualTo(ServiceSource.EDUHUB_SERVICE);
        assertThat(emailNoti.getEventType()).isEqualTo(EventType.ADMISSION_UPDATE);
    }

    // =====================================================
    // 2. Rate limit 1 channel, skip channel đó, tiếp tục channel khác
    // =====================================================
    @Test
    @DisplayName("2. should skip channel when rate limited and continue with other channels")
    void should_skipRateLimitedChannel_and_continue() {
        // given
        // EMAIL bị rate limit
        doThrow(new RateLimitingException(ErrorCode.MESSAGE_LIMIT_EXCEEDED))
                .when(rateLimitingService)
                .rateLimiting(eq("user-123"), eq(Channel.EMAIL), any(), any());

        // PUSH bình thường
        doNothing().when(rateLimitingService).rateLimiting(eq("user-123"), eq(Channel.PUSH), any(), any());

        // when
        consumer.consume(event);

        // then - không ném exception ra ngoài
        verify(notificationProcessorService, times(1)).sendExternal(any(Notification.class));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationProcessorService).sendExternal(captor.capture());
        assertThat(captor.getValue().getChannel()).isEqualTo(Channel.PUSH);
    }

    // =====================================================
    // 3. Exception khác, reject message (vào DLQ)
    // =====================================================
    @Test
    @DisplayName("3. should reject message to DLQ when unexpected exception occurs")
    void should_rejectMessage_when_unexpectedException() {
        // given
        doNothing().when(rateLimitingService).rateLimiting(any(), any(), any(), any());

        // Giả lập lỗi khi send
        doThrow(new RuntimeException("Database connection failed"))
                .when(notificationProcessorService)
                .sendExternal(any(Notification.class));

        // when + then
        assertThatThrownBy(() -> consumer.consume(event))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasCauseInstanceOf(RuntimeException.class)
                .hasRootCauseMessage("Database connection failed");
    }

    // =====================================================
    // 4. Kiểm tra mapping contact theo channel
    // =====================================================
    @Nested
    @DisplayName("4. Contact mapping by channel")
    class ContactMappingTests {

        @Test
        @DisplayName("should map correct contact for each channel")
        void should_mapCorrectContact() {
            // given
            event = event.toBuilder()
                    .channels(Set.of(Channel.EMAIL, Channel.PUSH, Channel.IN_APP))
                    .build();

            // when
            consumer.consume(event);

            // then
            ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
            verify(notificationProcessorService, times(3)).sendExternal(captor.capture());

            Map<Channel, String> contactMap = captor.getAllValues().stream()
                    .collect(java.util.stream.Collectors.toMap(
                            Notification::getChannel, Notification::getRecipientContact));

            assertThat(contactMap)
                    .containsEntry(Channel.EMAIL, "user@example.com")
                    .containsEntry(Channel.PUSH, "device-token-abc")
                    .containsEntry(Channel.IN_APP, "user-123");
        }
    }

    // =====================================================
    // 5. Chỉ có 1 channel
    // =====================================================
    @Test
    @DisplayName("5. should process single channel event correctly")
    void should_processSingleChannel() {
        // given
        event = event.toBuilder().channels(Set.of(Channel.EMAIL)).build();

        // when
        consumer.consume(event);

        // then
        verify(notificationProcessorService, times(1)).sendExternal(any(Notification.class));
        verify(rateLimitingService, times(1)).rateLimiting(eq("user-123"), eq(Channel.EMAIL), any(), any());
    }
}
