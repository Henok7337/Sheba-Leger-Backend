package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

public class CreateLocationRequest {
    @NotBlank
    @Size(max = 150)
    private String locationName;
    @NotBlank
    @Size(max = 100)
    private String region;
    private String status;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class CreateLocationRequestBuilder {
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
        CreateLocationRequestBuilder() {
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateLocationRequest.CreateLocationRequestBuilder locationName(final String locationName) {
            this.locationName = locationName;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateLocationRequest.CreateLocationRequestBuilder region(final String region) {
            this.region = region;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateLocationRequest.CreateLocationRequestBuilder status(final String status) {
            this.status = status;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateLocationRequest build() {
            return new CreateLocationRequest(this.locationName, this.region, this.status);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "CreateLocationRequest.CreateLocationRequestBuilder(locationName=" + this.locationName + ", region=" + this.region + ", status=" + this.status + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static CreateLocationRequest.CreateLocationRequestBuilder builder() {
        return new CreateLocationRequest.CreateLocationRequestBuilder();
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

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof CreateLocationRequest)) return false;
        final CreateLocationRequest other = (CreateLocationRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$locationName = this.getLocationName();
        final java.lang.Object other$locationName = other.getLocationName();
        if (this$locationName == null ? other$locationName != null : !this$locationName.equals(other$locationName)) return false;
        final java.lang.Object this$region = this.getRegion();
        final java.lang.Object other$region = other.getRegion();
        if (this$region == null ? other$region != null : !this$region.equals(other$region)) return false;
        final java.lang.Object this$status = this.getStatus();
        final java.lang.Object other$status = other.getStatus();
        if (this$status == null ? other$status != null : !this$status.equals(other$status)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof CreateLocationRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $locationName = this.getLocationName();
        result = result * PRIME + ($locationName == null ? 43 : $locationName.hashCode());
        final java.lang.Object $region = this.getRegion();
        result = result * PRIME + ($region == null ? 43 : $region.hashCode());
        final java.lang.Object $status = this.getStatus();
        result = result * PRIME + ($status == null ? 43 : $status.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "CreateLocationRequest(locationName=" + this.getLocationName() + ", region=" + this.getRegion() + ", status=" + this.getStatus() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public CreateLocationRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public CreateLocationRequest(final String locationName, final String region, final String status) {
        this.locationName = locationName;
        this.region = region;
        this.status = status;
    }
}
