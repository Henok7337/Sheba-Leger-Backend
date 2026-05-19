package com.shebaledger.core.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "locations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(nullable = false, length = 100)
    private String region;

    @Column(length = 100)
    private String subcity;

    @Column(length = 100)
    private String woreda;

    @Column(length = 100)
    private String kebele;

    @Column(name = "maximum_members")
    private Integer maximumMembers;

    @Column(name = "interest_rate", precision = 5, scale = 2)
    private BigDecimal interestRate;

    @Column(name = "share_value", precision = 19, scale = 4)
    private BigDecimal shareValue;

    @Convert(converter = com.shebaledger.core.entity.converter.LocationStatusConverter.class)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private LocationStatus status = LocationStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false, nullable = false)
    private Instant createdAt;

    @PrePersist
    protected void initializeDefaults() {
        if (this.tenantId == null) {
            this.tenantId = UUID.randomUUID();
        }
        if (this.status == null) {
            this.status = LocationStatus.ACTIVE;
        }
    }

    public enum LocationStatus {
        ACTIVE, INACTIVE
    }
}
