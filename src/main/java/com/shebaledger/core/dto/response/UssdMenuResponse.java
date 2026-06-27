package com.shebaledger.core.dto.response;

import lombok.*;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UssdMenuResponse {
    private UUID id;
    private String menuKey;
    private String menuCode;
    private String displayText;
    private String parentMenuKey;
    private boolean active;
    private int sortOrder;
}
