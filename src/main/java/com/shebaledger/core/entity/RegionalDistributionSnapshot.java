package com.shebaledger.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "regional_distribution_snapshots")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegionalDistributionSnapshot {
    @Id
    @Column(nullable = false, length = 100)
    private String region;

    @Column(name = "group_count", nullable = false)
    private long groupCount;

    @Column(name = "total_capital", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalCapital;

    @Column(name = "total_capital_percentage", nullable = false, precision = 7, scale = 2)
    private BigDecimal totalCapitalPercentage;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void normalize() {
        if (region != null) {
            region = region.trim();
        }
        if (totalCapital == null) {
            totalCapital = BigDecimal.ZERO;
        }
        if (totalCapitalPercentage == null) {
            totalCapitalPercentage = BigDecimal.ZERO;
        }
    }
}