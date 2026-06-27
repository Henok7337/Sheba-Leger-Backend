package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManualSyncRequest {
    private UUID groupId;

    @NotBlank
    private String deviceId;

    private String notes;
}
