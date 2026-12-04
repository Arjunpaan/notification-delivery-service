package com.arjunpaan.notification.domain;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationRepository {

    private static final String SELECT =
            "SELECT id, channel, recipient, message, status, attempts FROM notifications WHERE id = :id";

    private final JdbcClient jdbc;

    public NotificationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(Notification n) {
        jdbc.sql("""
                INSERT INTO notifications (id, channel, recipient, message, status, attempts)
                VALUES (:id, :channel, :recipient, :message, :status, :attempts)
                """)
                .param("id", n.id())
                .param("channel", n.channel().name())
                .param("recipient", n.recipient())
                .param("message", n.message())
                .param("status", n.status().name())
                .param("attempts", n.attempts())
                .update();
    }

    public Optional<Notification> findById(UUID id) {
        return jdbc.sql(SELECT).param("id", id).query(NotificationRepository::map).optional();
    }

    /** Locks the row until the current transaction ends, so two consumers cannot send it together. */
    public Optional<Notification> findByIdForUpdate(UUID id) {
        return jdbc.sql(SELECT + " FOR UPDATE").param("id", id).query(NotificationRepository::map).optional();
    }

    public void recordAttempt(UUID id, int attempts) {
        jdbc.sql("UPDATE notifications SET attempts = :attempts, updated_at = now() WHERE id = :id")
                .param("attempts", attempts).param("id", id).update();
    }

    public void markSent(UUID id) {
        jdbc.sql("UPDATE notifications SET status = 'SENT', updated_at = now() WHERE id = :id")
                .param("id", id).update();
    }

    public void markFailed(UUID id) {
        jdbc.sql("UPDATE notifications SET status = 'FAILED', updated_at = now() WHERE id = :id AND status <> 'SENT'")
                .param("id", id).update();
    }

    private static Notification map(ResultSet rs, int row) throws SQLException {
        return new Notification(
                rs.getObject("id", UUID.class),
                Channel.valueOf(rs.getString("channel")),
                rs.getString("recipient"),
                rs.getString("message"),
                Status.valueOf(rs.getString("status")),
                rs.getInt("attempts"));
    }
}
