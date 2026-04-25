package com.shebaledger.core.dto.response;

import com.shebaledger.core.entity.SmsSendRecord;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmsSendRecordResponse {
    private UUID id;
    private String actorId;
    private UUID templateId;
    private String templateName;
    private String templateType;
    private SmsSendRecord.SmsSendStatus status;
    private Integer recipientCount;
    private String renderedMessage;
    private String provider;
    private Instant startedAt;
    private Instant completedAt;
    private Instant createdAt;
}
