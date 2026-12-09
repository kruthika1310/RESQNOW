package model;

import java.sql.Timestamp;

/** One row of the tracking timeline (a status and when it happened). */
public class StatusHistory {
    private String status;
    private Timestamp changedAt;

    public StatusHistory(String status, Timestamp changedAt) {
        this.status = status;
        this.changedAt = changedAt;
    }
    public String getStatus() { return status; }
    public Timestamp getChangedAt() { return changedAt; }
}
