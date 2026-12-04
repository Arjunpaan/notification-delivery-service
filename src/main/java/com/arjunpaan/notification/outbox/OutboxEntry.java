package com.arjunpaan.notification.outbox;

import java.util.UUID;

public record OutboxEntry(long id, UUID notificationId) {
}
