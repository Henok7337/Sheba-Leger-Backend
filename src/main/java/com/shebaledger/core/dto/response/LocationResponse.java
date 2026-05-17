package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

public class LocationResponse {
    private UUID id;
    private UUID tenantId;
    private String region;
    private String subcity;
    private String woreda;
    private String kebele;
    private String status;
    private Instant createdAt;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class LocationResponseBuilder {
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
        private String status;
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
        public LocationResponse.LocationResponseBuilder tenantId(final UUID tenantId) {
            this.tenantId = tenantId;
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
        public LocationResponse.LocationResponseBuilder subcity(final String subcity) {
            this.subcity = subcity;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse.LocationResponseBuilder woreda(final String woreda) {
            this.woreda = woreda;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse.LocationResponseBuilder kebele(final String kebele) {
            this.kebele = kebele;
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
        public LocationResponse.LocationResponseBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LocationResponse build() {
            return new LocationResponse(this.id, this.tenantId, this.region, this.subcity, this.woreda, this.kebele, this.status, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "LocationResponse.LocationResponseBuilder(id=" + this.id + ", tenantId=" + this.tenantId + ", region=" + this.region + ", subcity=" + this.subcity + ", woreda=" + this.woreda + ", kebele=" + this.kebele + ", status=" + this.status + ", createdAt=" + this.createdAt + ")";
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
    public String getStatus() {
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
    public void setStatus(final String status) {
        this.status = status;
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
        final java.lang.Object this$id = this.getId();
        final java.lang.Object other$id = other.getId();
        if (this$id == null ? other$id != null : !this$id.equals(other$id)) return false;
        final java.lang.Object this$tenantId = this.getTenantId();
        final java.lang.Object other$tenantId = other.getTenantId();
        if (this$tenantId == null ? other$tenantId != null : !this$tenantId.equals(other$tenantId)) return false;
        final java.lang.Object this$region = this.getRegion();
        final java.lang.Object other$region = other.getRegion();
        if (this$region == null ? other$region != null : !this$region.equals(other$region)) return false;
        final java.lang.Object this$subcity = this.getSubcity();
        final java.lang.Object other$subcity = other.getSubcity();
        if (this$subcity == null ? other$subcity != null : !this$subcity.equals(other$subcity)) return false;
        final java.lang.Object this$woreda = this.getWoreda();
        final java.lang.Object other$woreda = other.getWoreda();
        if (this$woreda == null ? other$woreda != null : !this$woreda.equals(other$woreda)) return false;
        final java.lang.Object this$kebele = this.getKebele();
        final java.lang.Object other$kebele = other.getKebele();
        if (this$kebele == null ? other$kebele != null : !this$kebele.equals(other$kebele)) return false;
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
        final java.lang.Object $id = this.getId();
        result = result * PRIME + ($id == null ? 43 : $id.hashCode());
        final java.lang.Object $tenantId = this.getTenantId();
        result = result * PRIME + ($tenantId == null ? 43 : $tenantId.hashCode());
        final java.lang.Object $region = this.getRegion();
        result = result * PRIME + ($region == null ? 43 : $region.hashCode());
        final java.lang.Object $subcity = this.getSubcity();
        result = result * PRIME + ($subcity == null ? 43 : $subcity.hashCode());
        final java.lang.Object $woreda = this.getWoreda();
        result = result * PRIME + ($woreda == null ? 43 : $woreda.hashCode());
        final java.lang.Object $kebele = this.getKebele();
        result = result * PRIME + ($kebele == null ? 43 : $kebele.hashCode());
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
        return "LocationResponse(id=" + this.getId() + ", tenantId=" + this.getTenantId() + ", region=" + this.getRegion() + ", subcity=" + this.getSubcity() + ", woreda=" + this.getWoreda() + ", kebele=" + this.getKebele() + ", status=" + this.getStatus() + ", createdAt=" + this.getCreatedAt() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public LocationResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public LocationResponse(final UUID id, final UUID tenantId, final String region, final String subcity, final String woreda, final String kebele, final String status, final Instant createdAt) {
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
