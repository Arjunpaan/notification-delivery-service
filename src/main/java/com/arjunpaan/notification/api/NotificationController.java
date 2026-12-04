package com.arjunpaan.notification.api;

import com.arjunpaan.notification.domain.Notification;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Notification> create(@Valid @RequestBody CreateNotificationRequest request) {
        Notification n = service.create(request);
        return ResponseEntity.accepted()
                .location(URI.create("/api/notifications/" + n.id()))
                .body(n);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Notification> get(@PathVariable("id") UUID id) {
        return ResponseEntity.of(service.find(id));
    }
}
