package com.arjunpaan.notification.api;

import com.arjunpaan.notification.domain.Channel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateNotificationRequest(
        @NotNull Channel channel,
        @NotBlank @Size(max = 255) String recipient,
        @NotBlank @Size(max = 2000) String message) {
}
