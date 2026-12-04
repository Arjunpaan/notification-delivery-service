package com.arjunpaan.notification.domain;

import java.util.UUID;

public record Notification(UUID id, Channel channel, String recipient, String message,
                           Status status, int attempts) {
}
