package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateLocationRequest {
    @NotNull
    private UUID tenantId;
    
    @NotBlank
    @Size(max = 100)
    private String region;
    
    @Size(max = 100)
    private String subcity;
    
    @Size(max = 100)
    private String woreda;
    
    @Size(max = 100)
    private String kebele;
    
    private String status;
}
