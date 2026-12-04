package com.arjunpaan.notification.delivery;

import com.arjunpaan.notification.domain.Notification;
import com.arjunpaan.notification.domain.NotificationRepository;
import com.arjunpaan.notification.domain.Status;
import com.arjunpaan.notification.provider.NotificationProvider;
import com.arjunpaan.notification.provider.ProviderException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryService {

    private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);

    private final NotificationRepository notifications;
    private final NotificationProvider provider;

    public DeliveryService(NotificationRepository notifications, NotificationProvider provider) {
        this.notifications = notifications;
        this.provider = provider;
    }

    // noRollbackFor keeps the attempt count even when the provider fails.
    @Transactional(noRollbackFor = ProviderException.class)
    public void deliver(UUID id) {
        Notification n = notifications.findByIdForUpdate(id).orElse(null);
        if (n == null) {
            log.warn("Unknown notification {}, ignoring", id);
            return;
        }
        if (n.status() == Status.SENT) {
            log.info("Notification {} already sent, skipping duplicate", id);
            return;
        }
        int attempt = n.attempts() + 1;
        notifications.recordAttempt(id, attempt);
        provider.send(n, attempt);
        notifications.markSent(id);
    }
}
