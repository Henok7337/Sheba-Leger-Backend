package com.shebaledger.core.dto.response;

import java.time.Instant;
import java.util.UUID;

public class SecurityEventResponse {

    private Long logId;
    private String eventId;       // SEC-000001 display identifier
    private String actorId;
    private String actorEmail;    // email / display name stored in actorName field
    private String action;        // raw action constant
    private String eventType;     // human-readable event type
    private String status;        // SUCCESS / BLOCKED / WARNING
    private String actionResult;  // Access Granted, Access Denied, etc.
    private String entityType;
    private String ipAddress;
    private UUID entityId;
    private Instant eventTimestamp;

    public SecurityEventResponse() {}

    private SecurityEventResponse(Builder b) {
        this.logId = b.logId;
        this.eventId = b.eventId;
        this.actorId = b.actorId;
        this.actorEmail = b.actorEmail;
        this.action = b.action;
        this.eventType = b.eventType;
        this.status = b.status;
        this.actionResult = b.actionResult;
        this.entityType = b.entityType;
        this.ipAddress = b.ipAddress;
        this.entityId = b.entityId;
        this.eventTimestamp = b.eventTimestamp;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Long logId;
        private String eventId;
        private String actorId;
        private String actorEmail;
        private String action;
        private String eventType;
        private String status;
        private String actionResult;
        private String entityType;
        private String ipAddress;
        private UUID entityId;
        private Instant eventTimestamp;

        public Builder logId(Long v)           { this.logId = v; return this; }
        public Builder eventId(String v)       { this.eventId = v; return this; }
        public Builder actorId(String v)       { this.actorId = v; return this; }
        public Builder actorEmail(String v)    { this.actorEmail = v; return this; }
        public Builder action(String v)        { this.action = v; return this; }
        public Builder eventType(String v)     { this.eventType = v; return this; }
        public Builder status(String v)        { this.status = v; return this; }
        public Builder actionResult(String v)  { this.actionResult = v; return this; }
        public Builder entityType(String v)    { this.entityType = v; return this; }
        public Builder ipAddress(String v)     { this.ipAddress = v; return this; }
        public Builder entityId(UUID v)        { this.entityId = v; return this; }
        public Builder eventTimestamp(Instant v) { this.eventTimestamp = v; return this; }
        public SecurityEventResponse build()   { return new SecurityEventResponse(this); }
    }

    // ── Getters ───────────────────────────────────────────────────────────────
    public Long getLogId()             { return logId; }
    public String getEventId()         { return eventId; }
    public String getActorId()         { return actorId; }
    public String getActorEmail()      { return actorEmail; }
    public String getAction()          { return action; }
    public String getEventType()       { return eventType; }
    public String getStatus()          { return status; }
    public String getActionResult()    { return actionResult; }
    public String getEntityType()      { return entityType; }
    public String getIpAddress()       { return ipAddress; }
    public UUID getEntityId()          { return entityId; }
    public Instant getEventTimestamp() { return eventTimestamp; }

    // ── Setters ───────────────────────────────────────────────────────────────
    public void setLogId(Long v)             { this.logId = v; }
    public void setEventId(String v)         { this.eventId = v; }
    public void setActorId(String v)         { this.actorId = v; }
    public void setActorEmail(String v)      { this.actorEmail = v; }
    public void setAction(String v)          { this.action = v; }
    public void setEventType(String v)       { this.eventType = v; }
    public void setStatus(String v)          { this.status = v; }
    public void setActionResult(String v)    { this.actionResult = v; }
    public void setEntityType(String v)      { this.entityType = v; }
    public void setIpAddress(String v)       { this.ipAddress = v; }
    public void setEntityId(UUID v)          { this.entityId = v; }
    public void setEventTimestamp(Instant v) { this.eventTimestamp = v; }
}