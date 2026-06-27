package com.shebaledger.core.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "vsla_groups")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Getter
@Setter
@Builder
@AllArgsConstructor
public class VSLAGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 120)
    private String groupName;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal shareValue;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal interestRate;

    @Builder.Default
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalCapital = BigDecimal.ZERO;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GroupStatus status = GroupStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    private Location location;

    @Builder.Default
    @JsonManagedReference("group-members")
    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Member> members = new ArrayList<>();

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    /**
     * JPA and direct {@code new VSLAGroup()} construction apply the same field defaults the builder
     * applies via {@code @Builder.Default} (graph/sync services create groups this way).
     */
    public VSLAGroup() {
        this.totalCapital = BigDecimal.ZERO;
        this.status = GroupStatus.ACTIVE;
        this.members = new ArrayList<>();
    }

    public enum GroupStatus {
        ACTIVE, INACTIVE, ARCHIVED;
    }
}
