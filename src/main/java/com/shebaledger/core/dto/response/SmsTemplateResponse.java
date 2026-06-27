package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmsTemplateResponse {
    private UUID id;
    private String templateName;
    private String type;
    private String body;
    private String description;
    private boolean active;
    private Instant createdAt;
}
