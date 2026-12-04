package com.arjunpaan.notification.provider;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.arjunpaan.notification.domain.Channel;
import com.arjunpaan.notification.domain.Notification;
import com.arjunpaan.notification.domain.Status;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MockProviderTest {

    private final MockProvider provider = new MockProvider();

    @Test
    void sendsNormalRecipient() {
        assertDoesNotThrow(() -> provider.send(to("a@example.com"), 1));
    }

    @Test
    void flakyRecipientSucceedsOnThirdAttempt() {
        assertThrows(ProviderException.class, () -> provider.send(to("flaky@example.com"), 1));
        assertThrows(ProviderException.class, () -> provider.send(to("flaky@example.com"), 2));
        assertDoesNotThrow(() -> provider.send(to("flaky@example.com"), 3));
    }

    @Test
    void failRecipientAlwaysFails() {
        assertThrows(ProviderException.class, () -> provider.send(to("fail@example.com"), 10));
    }

    private static Notification to(String recipient) {
        return new Notification(UUID.randomUUID(), Channel.EMAIL, recipient, "hi", Status.PENDING, 0);
    }
}
