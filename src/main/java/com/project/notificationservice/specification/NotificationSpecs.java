package com.project.notificationservice.specification;

import com.project.notificationservice.entity.Notification;
import com.project.notificationservice.enums.Channel;
import com.project.notificationservice.enums.NotificationStatus;
import com.project.notificationservice.enums.ServiceSource;
import com.project.notificationservice.request.NotificationSearchRequest;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class NotificationSpecs {
    private NotificationSpecs() {}

    public static Specification<Notification> hasStatus(NotificationStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Notification> hasChannel(Channel channel) {
        return (root, query, cb) -> cb.equal(root.get("channel"), channel);
    }

    public static Specification<Notification> hasSource(ServiceSource source) {
        return (root, query, cb) -> cb.equal(root.get("source"), source);
    }

    public static Specification<Notification> withCriteria(NotificationSearchRequest criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (criteria.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
            }
            if (criteria.getChannel() != null) {
                predicates.add(cb.equal(root.get("channel"), criteria.getChannel()));
            }
            if (criteria.getSource() != null) {
                predicates.add(cb.equal(root.get("source"), criteria.getSource()));
            }
            if (StringUtils.hasText(criteria.getRecipientId())) {
                predicates.add(cb.equal(root.get("recipientId"), criteria.getRecipientId()));
            }
            if (StringUtils.hasText(criteria.getEventId())) {
                predicates.add(cb.equal(root.get("eventId"), criteria.getEventId()));
            }
            if (criteria.getFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), criteria.getFrom()));
            }
            if (criteria.getTo() != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), criteria.getTo()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
