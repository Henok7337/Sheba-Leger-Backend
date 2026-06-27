package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ussd_menus")
@Getter
@Setter
@Builder
@AllArgsConstructor
public class UssdMenu {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String menuKey;

    @Column(nullable = false, length = 40)
    private String menuCode;

    @Column(nullable = false, length = 300)
    private String displayText;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    @Builder.Default
    @Column(nullable = false)
    private Integer sortOrder = 0;

    @Column(length = 100)
    private String parentMenuKey;

    @CreationTimestamp
    private Instant createdAt;

    /** Preserve active/sortOrder defaults for JPA / {@code new UssdMenu()} (see Loan for rationale). */
    public UssdMenu() {
        this.active = true;
        this.sortOrder = 0;
    }
}
