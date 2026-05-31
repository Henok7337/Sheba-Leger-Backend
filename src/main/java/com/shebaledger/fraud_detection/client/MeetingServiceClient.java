package com.shebaledger.fraud_detection.client;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface MeetingServiceClient {

    /** Check presence by explicit meeting ID (for transactions that carry a meetingId). */
    boolean isMemberPresent(UUID memberId, UUID meetingId);

    /**
     * Resolve the meeting that was active for a group at the given instant and check
     * the member's attendance in it. Returns:
     * <ul>
     *   <li>{@code Optional.of(true)}  — member was present (PRESENT or LATE)</li>
     *   <li>{@code Optional.of(false)} — member was absent</li>
     *   <li>{@code Optional.empty()}   — no meeting context found; verification skipped</li>
     * </ul>
     */
    Optional<Boolean> verifyPresenceAtTime(UUID memberId, UUID groupId, Instant timestamp);
}

