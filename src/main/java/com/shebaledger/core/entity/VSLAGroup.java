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
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalCapital;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GroupStatus status;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    private Location location;
    @JsonManagedReference("group-members")
    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Member> members;
    @CreationTimestamp
    private Instant createdAt;
    @UpdateTimestamp
    private Instant updatedAt;


    public enum GroupStatus {
        ACTIVE, INACTIVE, ARCHIVED;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static BigDecimal $default$totalCapital() {
        return BigDecimal.ZERO;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static GroupStatus $default$status() {
        return GroupStatus.ACTIVE;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static List<Member> $default$members() {
        return new ArrayList<>();
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class VSLAGroupBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID id;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String groupName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal shareValue;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal interestRate;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean totalCapital$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal totalCapital$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean status$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private GroupStatus status$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Location location;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean members$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private List<Member> members$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant updatedAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        VSLAGroupBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder id(final UUID id) {
            this.id = id;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder groupName(final String groupName) {
            this.groupName = groupName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder shareValue(final BigDecimal shareValue) {
            this.shareValue = shareValue;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder interestRate(final BigDecimal interestRate) {
            this.interestRate = interestRate;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder totalCapital(final BigDecimal totalCapital) {
            this.totalCapital$value = totalCapital;
            totalCapital$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder status(final GroupStatus status) {
            this.status$value = status;
            status$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder location(final Location location) {
            this.location = location;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder members(final List<Member> members) {
            this.members$value = members;
            members$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup.VSLAGroupBuilder updatedAt(final Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public VSLAGroup build() {
            BigDecimal totalCapital$value = this.totalCapital$value;
            if (!this.totalCapital$set) totalCapital$value = VSLAGroup.$default$totalCapital();
            GroupStatus status$value = this.status$value;
            if (!this.status$set) status$value = VSLAGroup.$default$status();
            List<Member> members$value = this.members$value;
            if (!this.members$set) members$value = VSLAGroup.$default$members();
            return new VSLAGroup(this.id, this.groupName, this.shareValue, this.interestRate, totalCapital$value, status$value, this.location, members$value, this.createdAt, this.updatedAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "VSLAGroup.VSLAGroupBuilder(id=" + this.id + ", groupName=" + this.groupName + ", shareValue=" + this.shareValue + ", interestRate=" + this.interestRate + ", totalCapital$value=" + this.totalCapital$value + ", status$value=" + this.status$value + ", location=" + this.location + ", members$value=" + this.members$value + ", createdAt=" + this.createdAt + ", updatedAt=" + this.updatedAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static VSLAGroup.VSLAGroupBuilder builder() {
        return new VSLAGroup.VSLAGroupBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getId() {
        return this.id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getGroupName() {
        return this.groupName;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getShareValue() {
        return this.shareValue;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getInterestRate() {
        return this.interestRate;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getTotalCapital() {
        return this.totalCapital;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public GroupStatus getStatus() {
        return this.status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Location getLocation() {
        return this.location;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public List<Member> getMembers() {
        return this.members;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCreatedAt() {
        return this.createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setId(final UUID id) {
        this.id = id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroupName(final String groupName) {
        this.groupName = groupName;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setShareValue(final BigDecimal shareValue) {
        this.shareValue = shareValue;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setInterestRate(final BigDecimal interestRate) {
        this.interestRate = interestRate;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalCapital(final BigDecimal totalCapital) {
        this.totalCapital = totalCapital;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStatus(final GroupStatus status) {
        this.status = status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setLocation(final Location location) {
        this.location = location;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMembers(final List<Member> members) {
        this.members = members;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setUpdatedAt(final Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public VSLAGroup() {
        this.totalCapital = VSLAGroup.$default$totalCapital();
        this.status = VSLAGroup.$default$status();
        this.members = VSLAGroup.$default$members();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public VSLAGroup(final UUID id, final String groupName, final BigDecimal shareValue, final BigDecimal interestRate, final BigDecimal totalCapital, final GroupStatus status, final Location location, final List<Member> members, final Instant createdAt, final Instant updatedAt) {
        this.id = id;
        this.groupName = groupName;
        this.shareValue = shareValue;
        this.interestRate = interestRate;
        this.totalCapital = totalCapital;
        this.status = status;
        this.location = location;
        this.members = members;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
