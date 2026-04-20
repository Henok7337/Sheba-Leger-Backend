package com.shebaledger.fraud_detection.client;

import java.util.UUID;

public interface MeetingServiceClient {
    boolean isMemberPresent(UUID memberId, UUID meetingId);
}

