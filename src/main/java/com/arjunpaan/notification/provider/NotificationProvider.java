package com.arjunpaan.notification.provider;

import com.arjunpaan.notification.domain.Notification;

public interface NotificationProvider {
    void send(Notification notification, int attempt);
}
