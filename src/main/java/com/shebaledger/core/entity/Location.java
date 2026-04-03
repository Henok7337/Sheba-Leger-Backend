package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "locations")
public class Location {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true, length = 150)
    private String locationName;
    @Column(nullable = false, length = 100)
    private String region;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LocationStatus status;
    @CreationTimestamp
    private Instant createdAt;


    public enum LocationStatus {
        ACTIVE, INACTIVE;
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
        private String locationName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String region;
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
        public Location.LocationBuilder locationName(final String locationName) {
            this.locationName = locationName;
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
            return new Location(this.id, this.locationName, this.region, status$value, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "Location.LocationBuilder(id=" + this.id + ", locationName=" + this.locationName + ", region=" + this.region + ", status$value=" + this.status$value + ", createdAt=" + this.createdAt + ")";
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
    public String getLocationName() {
        return this.locationName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getRegion() {
        return this.region;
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
    public void setLocationName(final String locationName) {
        this.locationName = locationName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setRegion(final String region) {
        this.region = region;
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
    public Location(final UUID id, final String locationName, final String region, final LocationStatus status, final Instant createdAt) {
        this.id = id;
        this.locationName = locationName;
        this.region = region;
        this.status = status;
        this.createdAt = createdAt;
    }
}
