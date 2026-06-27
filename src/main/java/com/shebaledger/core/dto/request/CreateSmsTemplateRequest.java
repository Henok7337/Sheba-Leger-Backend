package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSmsTemplateRequest {
    @NotBlank
    @Size(max = 100)
    private String templateName;

    @NotBlank
    private String type;

    @NotBlank
    @Size(max = 1000)
    private String body;

    @Size(max = 200)
    private String description;
}
