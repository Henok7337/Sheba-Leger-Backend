package com.shebaledger.core.entity;

import jakarta.persistence.*;
import jakarta.persistence.Convert;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "locations")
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
    @Convert(converter = com.shebaledger.core.entity.converter.LocationStatusConverter.class)
    @Column(nullable = false, length = 20)
    private LocationStatus status;
    @CreationTimestamp
    private Instant createdAt;

    @PrePersist
    void initializeDefaults() {
        if (tenantId == null) {
            tenantId = UUID.randomUUID();
        }
    }


    public enum LocationStatus {
        ACTIVE, INACTIVE
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static LocationStatus $default$status() {
        return LocationStatus.ACTIVE;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class LocationBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID id;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID tenantId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String region;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String subcity;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String woreda;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String kebele;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean status$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private LocationStatus status$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        LocationBuilder() {
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Location.LocationBuilder id(final UUID id) {
            this.id = id;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Location.LocationBuilder tenantId(final UUID tenantId) {
            this.tenantId = tenantId;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Location.LocationBuilder region(final String region) {
            this.region = region;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Location.LocationBuilder subcity(final String subcity) {
            this.subcity = subcity;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Location.LocationBuilder woreda(final String woreda) {
            this.woreda = woreda;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Location.LocationBuilder kebele(final String kebele) {
            this.kebele = kebele;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Location.LocationBuilder status(final LocationStatus status) {
            this.status$value = status;
            status$set = true;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Location.LocationBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Location build() {
            LocationStatus status$value = this.status$value;
            if (!this.status$set) status$value = Location.$default$status();
            return new Location(this.id, this.tenantId, this.region, this.subcity, this.woreda, this.kebele, status$value, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "Location.LocationBuilder(id=" + this.id + ", tenantId=" + this.tenantId + ", region=" + this.region + ", subcity=" + this.subcity + ", woreda=" + this.woreda + ", kebele=" + this.kebele + ", status$value=" + this.status$value + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static Location.LocationBuilder builder() {
        return new Location.LocationBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getId() {
        return this.id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getTenantId() {
        return this.tenantId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getRegion() {
        return this.region;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getSubcity() {
        return this.subcity;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getWoreda() {
        return this.woreda;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getKebele() {
        return this.kebele;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public LocationStatus getStatus() {
        return this.status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCreatedAt() {
        return this.createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setId(final UUID id) {
        this.id = id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTenantId(final UUID tenantId) {
        this.tenantId = tenantId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setRegion(final String region) {
        this.region = region;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSubcity(final String subcity) {
        this.subcity = subcity;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setWoreda(final String woreda) {
        this.woreda = woreda;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setKebele(final String kebele) {
        this.kebele = kebele;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStatus(final LocationStatus status) {
        this.status = status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Location() {
        this.status = Location.$default$status();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Location(final UUID id, final UUID tenantId, final String region, final String subcity, final String woreda, final String kebele, final LocationStatus status, final Instant createdAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.region = region;
        this.subcity = subcity;
        this.woreda = woreda;
        this.kebele = kebele;
        this.status = status;
        this.createdAt = createdAt;
    }
}
