package com.shebaledger.core.dto.request;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RestoreBackupRequest {
    // boolean defaults to false (the prior explicit initializer).
    private boolean dropExistingData;
    private String confirmationToken;
}
