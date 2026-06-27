package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;
import java.util.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendSmsRequest {
    @NotEmpty
    private List<String> phoneNumbers;
    private String message;
    private UUID templateId;
    private Map<String, String> templateVariables;
    private UUID locationId;
}
