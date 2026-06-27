package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResolveAlertRequest {
    @NotBlank
    @Size(max = 500)
    private String resolutionNote;
}
