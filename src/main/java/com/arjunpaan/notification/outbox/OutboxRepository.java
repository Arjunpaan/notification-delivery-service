package com.arjunpaan.notification.outbox;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class OutboxRepository {

    private final JdbcClient jdbc;

    public OutboxRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void add(UUID notificationId) {
        jdbc.sql("INSERT INTO outbox (notification_id) VALUES (:id)")
                .param("id", notificationId).update();
    }

    /** SKIP LOCKED lets several app instances publish without picking the same rows. */
    public List<OutboxEntry> lockUnpublished(int limit) {
        return jdbc.sql("""
                SELECT id, notification_id FROM outbox
                WHERE published_at IS NULL
                ORDER BY id
                LIMIT :limit
                FOR UPDATE SKIP LOCKED
                """)
                .param("limit", limit)
                .query((rs, row) -> new OutboxEntry(rs.getLong("id"), rs.getObject("notification_id", UUID.class)))
                .list();
    }

    public void markPublished(long id) {
        jdbc.sql("UPDATE outbox SET published_at = now() WHERE id = :id").param("id", id).update();
    }
}
