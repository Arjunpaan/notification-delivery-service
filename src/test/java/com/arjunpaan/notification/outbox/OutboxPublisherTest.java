package com.arjunpaan.notification.outbox;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

class OutboxPublisherTest {

    private final OutboxRepository outbox = mock(OutboxRepository.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    private final OutboxPublisher publisher = new OutboxPublisher(outbox, kafka, "notifications");

    @Test
    void marksRowPublishedAfterKafkaConfirms() {
        when(outbox.lockUnpublished(50)).thenReturn(List.of(new OutboxEntry(1, UUID.randomUUID())));
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisher.publishPending();

        verify(outbox).markPublished(1);
    }

    @Test
    void keepsRowWhenKafkaIsDown() {
        when(outbox.lockUnpublished(50)).thenReturn(List.of(new OutboxEntry(1, UUID.randomUUID())));
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        publisher.publishPending();

        verify(outbox, never()).markPublished(anyLong());
    }
}
