package com.arjunpaan.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.verify;

import com.arjunpaan.notification.api.CreateNotificationRequest;
import com.arjunpaan.notification.domain.Channel;
import com.arjunpaan.notification.domain.Notification;
import com.arjunpaan.notification.domain.Status;
import com.arjunpaan.notification.provider.MockProvider;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

/** End-to-end tests with a real PostgreSQL and Kafka. Needs Docker. */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.outbox.poll-ms=200", "app.retry.delay-ms=200"})
class NotificationFlowTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.9.1");

    @Autowired
    TestRestTemplate rest;

    @Autowired
    KafkaTemplate<String, String> kafkaTemplate;

    @MockitoSpyBean
    MockProvider provider;

    @Test
    void sendsNotification() {
        UUID id = create("user@example.com");

        Notification result = awaitStatus(id, Status.SENT);

        assertThat(result.attempts()).isEqualTo(1);
    }

    @Test
    void retriesUntilProviderAccepts() {
        UUID id = create("flaky@example.com");

        Notification result = awaitStatus(id, Status.SENT);

        assertThat(result.attempts()).isEqualTo(3);
    }

    @Test
    void marksFailedAfterLastAttempt() {
        UUID id = create("fail@example.com");

        Notification result = awaitStatus(id, Status.FAILED);

        assertThat(result.attempts()).isEqualTo(4);
    }

    @Test
    void duplicateMessageIsNotSentTwice() {
        UUID id = create("once@example.com");
        awaitStatus(id, Status.SENT);

        kafkaTemplate.send("notifications", id.toString(), id.toString()).join();

        verify(provider, after(3000).times(1))
                .send(argThat(n -> n != null && n.id().equals(id)), anyInt());
    }

    @Test
    void rejectsInvalidRequest() {
        var response = rest.postForEntity("/api/notifications",
                Map.of("channel", "EMAIL", "recipient", "", "message", "hi"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void returns404ForUnknownId() {
        var response = rest.getForEntity("/api/notifications/" + UUID.randomUUID(), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private UUID create(String recipient) {
        var response = rest.postForEntity("/api/notifications",
                new CreateNotificationRequest(Channel.EMAIL, recipient, "hello"), Notification.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        return response.getBody().id();
    }

    private Notification awaitStatus(UUID id, Status expected) {
        return await().atMost(Duration.ofSeconds(60))
                .until(() -> rest.getForObject("/api/notifications/" + id, Notification.class),
                        n -> n.status() == expected);
    }
}
