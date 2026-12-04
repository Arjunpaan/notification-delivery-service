package com.arjunpaan.notification.provider;

import com.arjunpaan.notification.domain.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Pretends to be an email/SMS provider. The recipient text controls failures:
 * "fail" always fails, "flaky" fails on the first two attempts.
 */
@Component
public class MockProvider implements NotificationProvider {

    private static final Logger log = LoggerFactory.getLogger(MockProvider.class);

    @Override
    public void send(Notification notification, int attempt) {
        String recipient = notification.recipient();
        if (recipient.contains("fail") || (recipient.contains("flaky") && attempt <= 2)) {
            throw new ProviderException("Provider rejected notification " + notification.id());
        }
        log.info("Sent {} notification {}", notification.channel(), notification.id());
    }
}
