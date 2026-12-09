package model;

import java.sql.Timestamp;

/** One row of the notifications table. */
public class Notice {
    private final String message;
    private final Timestamp createdAt;
    private final boolean read;

    public Notice(String message, Timestamp createdAt, boolean read) {
        this.message = message;
        this.createdAt = createdAt;
        this.read = read;
    }
    public String getMessage() { return message; }
    public Timestamp getCreatedAt() { return createdAt; }
    public boolean isRead() { return read; }
}
