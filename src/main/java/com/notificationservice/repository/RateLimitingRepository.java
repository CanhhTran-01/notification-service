package com.notificationservice.repository;

import com.notificationservice.entity.RateLimiting;
import com.notificationservice.enums.Channel;
import com.notificationservice.enums.EventType;
import com.notificationservice.enums.ServiceSource;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

@Repository
public interface RateLimitingRepository extends JpaRepository<RateLimiting, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RateLimiting> findByRecipientIdAndChannelAndEventTypeAndSource(
            String recipientId, Channel channel, EventType eventType, ServiceSource source);
}
