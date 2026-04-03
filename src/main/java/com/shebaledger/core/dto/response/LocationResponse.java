package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

public class LocationResponse {
    private UUID id;
    private String locationName;
    private String region;
    private String status;
    private long groupCount;
    private Instant createdAt;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class LocationResponseBuilder {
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
        private String status;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long groupCount;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        LocationResponseBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse.LocationResponseBuilder id(final UUID id) {
            this.id = id;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse.LocationResponseBuilder locationName(final String locationName) {
            this.locationName = locationName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse.LocationResponseBuilder region(final String region) {
            this.region = region;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse.LocationResponseBuilder status(final String status) {
            this.status = status;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse.LocationResponseBuilder groupCount(final long groupCount) {
            this.groupCount = groupCount;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse.LocationResponseBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse build() {
            return new LocationResponse(this.id, this.locationName, this.region, this.status, this.groupCount, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "LocationResponse.LocationResponseBuilder(id=" + this.id + ", locationName=" + this.locationName + ", region=" + this.region + ", status=" + this.status + ", groupCount=" + this.groupCount + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static LocationResponse.LocationResponseBuilder builder() {
        return new LocationResponse.LocationResponseBuilder();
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
    public String getStatus() {
        return this.status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getGroupCount() {
        return this.groupCount;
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
    public void setStatus(final String status) {
        this.status = status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroupCount(final long groupCount) {
        this.groupCount = groupCount;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof LocationResponse)) return false;
        final LocationResponse other = (LocationResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.getGroupCount() != other.getGroupCount()) return false;
        final java.lang.Object this$id = this.getId();
        final java.lang.Object other$id = other.getId();
        if (this$id == null ? other$id != null : !this$id.equals(other$id)) return false;
        final java.lang.Object this$locationName = this.getLocationName();
        final java.lang.Object other$locationName = other.getLocationName();
        if (this$locationName == null ? other$locationName != null : !this$locationName.equals(other$locationName)) return false;
        final java.lang.Object this$region = this.getRegion();
        final java.lang.Object other$region = other.getRegion();
        if (this$region == null ? other$region != null : !this$region.equals(other$region)) return false;
        final java.lang.Object this$status = this.getStatus();
        final java.lang.Object other$status = other.getStatus();
        if (this$status == null ? other$status != null : !this$status.equals(other$status)) return false;
        final java.lang.Object this$createdAt = this.getCreatedAt();
        final java.lang.Object other$createdAt = other.getCreatedAt();
        if (this$createdAt == null ? other$createdAt != null : !this$createdAt.equals(other$createdAt)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof LocationResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final long $groupCount = this.getGroupCount();
        result = result * PRIME + (int) ($groupCount >>> 32 ^ $groupCount);
        final java.lang.Object $id = this.getId();
        result = result * PRIME + ($id == null ? 43 : $id.hashCode());
        final java.lang.Object $locationName = this.getLocationName();
        result = result * PRIME + ($locationName == null ? 43 : $locationName.hashCode());
        final java.lang.Object $region = this.getRegion();
        result = result * PRIME + ($region == null ? 43 : $region.hashCode());
        final java.lang.Object $status = this.getStatus();
        result = result * PRIME + ($status == null ? 43 : $status.hashCode());
        final java.lang.Object $createdAt = this.getCreatedAt();
        result = result * PRIME + ($createdAt == null ? 43 : $createdAt.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "LocationResponse(id=" + this.getId() + ", locationName=" + this.getLocationName() + ", region=" + this.getRegion() + ", status=" + this.getStatus() + ", groupCount=" + this.getGroupCount() + ", createdAt=" + this.getCreatedAt() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public LocationResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public LocationResponse(final UUID id, final String locationName, final String region, final String status, final long groupCount, final Instant createdAt) {
        this.id = id;
        this.locationName = locationName;
        this.region = region;
        this.status = status;
        this.groupCount = groupCount;
        this.createdAt = createdAt;
    }
}
