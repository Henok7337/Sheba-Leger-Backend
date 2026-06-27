package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RevokeSessionRequest {
    @NotBlank
    private String userId;
}
