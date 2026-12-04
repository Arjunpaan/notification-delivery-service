package com.arjunpaan.notification.api;

import com.arjunpaan.notification.domain.Notification;
import com.arjunpaan.notification.domain.NotificationRepository;
import com.arjunpaan.notification.domain.Status;
import com.arjunpaan.notification.outbox.OutboxRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notifications;
    private final OutboxRepository outbox;

    public NotificationService(NotificationRepository notifications, OutboxRepository outbox) {
        this.notifications = notifications;
        this.outbox = outbox;
    }

    /** Saves the request and its outbox row in one transaction: both are stored, or neither. */
    @Transactional
    public Notification create(CreateNotificationRequest request) {
        Notification n = new Notification(UUID.randomUUID(), request.channel(), request.recipient(),
                request.message(), Status.PENDING, 0);
        notifications.insert(n);
        outbox.add(n.id());
        return n;
    }

    public Optional<Notification> find(UUID id) {
        return notifications.findById(id);
    }
}
