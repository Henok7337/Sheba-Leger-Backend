package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

/**
 * Payload the Identity Server pushes to Core Server when a security-relevant
 * event occurs (login, password change, etc.).
 */
public class IdentitySecurityEventRequest {

    @NotBlank
    private String actorId;       // Subject claim / user ID from Identity Server

    private String actorEmail;    // User's email address
    private String actorName;     // Display name

    @NotBlank
    private String action;        // LOGIN_SUCCESS | LOGIN_FAILED | PASSWORD_CHANGED | DATA_EXPORT | …

    private String ipAddress;     // Original client IP captured by Identity Server
    private String deviceId;      // Device / user-agent identifier
    private Instant eventTimestamp; // When the event occurred (defaults to now if null)
    private String details;       // Optional free-text context

    public IdentitySecurityEventRequest() {}

    // ── Getters ───────────────────────────────────────────────────────────────
    public String getActorId()         { return actorId; }
    public String getActorEmail()      { return actorEmail; }
    public String getActorName()       { return actorName; }
    public String getAction()          { return action; }
    public String getIpAddress()       { return ipAddress; }
    public String getDeviceId()        { return deviceId; }
    public Instant getEventTimestamp() { return eventTimestamp; }
    public String getDetails()         { return details; }

    // ── Setters ───────────────────────────────────────────────────────────────
    public void setActorId(String v)         { this.actorId = v; }
    public void setActorEmail(String v)      { this.actorEmail = v; }
    public void setActorName(String v)       { this.actorName = v; }
    public void setAction(String v)          { this.action = v; }
    public void setIpAddress(String v)       { this.ipAddress = v; }
    public void setDeviceId(String v)        { this.deviceId = v; }
    public void setEventTimestamp(Instant v) { this.eventTimestamp = v; }
    public void setDetails(String v)         { this.details = v; }
}