package com.arjunpaan.notification.delivery;

import com.arjunpaan.notification.domain.NotificationRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final DeliveryService delivery;
    private final NotificationRepository notifications;

    public NotificationConsumer(DeliveryService delivery, NotificationRepository notifications) {
        this.delivery = delivery;
        this.notifications = notifications;
    }

    // A failed message goes to a retry topic with a longer delay each time,
    // and to the dead-letter topic after the last attempt.
    @RetryableTopic(
            attempts = "${app.retry.attempts}",
            backoff = @Backoff(delayExpression = "${app.retry.delay-ms}",
                    multiplierExpression = "${app.retry.multiplier}"))
    @KafkaListener(topics = "${app.topic}")
    public void onMessage(String notificationId) {
        delivery.deliver(UUID.fromString(notificationId));
    }

    @DltHandler
    public void onDeadLetter(String notificationId) {
        log.error("Giving up on notification {}", notificationId);
        notifications.markFailed(UUID.fromString(notificationId));
    }
}
