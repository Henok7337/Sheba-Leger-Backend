package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UssdResponseRequest {
    @NotBlank
    private String sessionId;
    @NotBlank
    private String serviceCode;
    @NotBlank
    private String phoneNumber;
    private String text;
    private String networkCode;
}
