package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.UUID;

public class CreateLocationRequest {
    @NotNull
    private UUID tenantId;
    @NotBlank
    @Size(max = 100)
    private String region;
    @Size(max = 100)
    private String subcity;
    @Size(max = 100)
    private String woreda;
    @Size(max = 100)
    private String kebele;
    private String status;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class CreateLocationRequestBuilder {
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
        CreateLocationRequestBuilder() {
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateLocationRequest.CreateLocationRequestBuilder tenantId(final UUID tenantId) {
            this.tenantId = tenantId;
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
        public CreateLocationRequest.CreateLocationRequestBuilder subcity(final String subcity) {
            this.subcity = subcity;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateLocationRequest.CreateLocationRequestBuilder woreda(final String woreda) {
            this.woreda = woreda;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateLocationRequest.CreateLocationRequestBuilder kebele(final String kebele) {
            this.kebele = kebele;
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
            return new CreateLocationRequest(this.tenantId, this.region, this.subcity, this.woreda, this.kebele, this.status);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "CreateLocationRequest.CreateLocationRequestBuilder(tenantId=" + this.tenantId + ", region=" + this.region + ", subcity=" + this.subcity + ", woreda=" + this.woreda + ", kebele=" + this.kebele + ", status=" + this.status + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static CreateLocationRequest.CreateLocationRequestBuilder builder() {
        return new CreateLocationRequest.CreateLocationRequestBuilder();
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

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof CreateLocationRequest)) return false;
        final CreateLocationRequest other = (CreateLocationRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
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
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "CreateLocationRequest(tenantId=" + this.getTenantId() + ", region=" + this.getRegion() + ", subcity=" + this.getSubcity() + ", woreda=" + this.getWoreda() + ", kebele=" + this.getKebele() + ", status=" + this.getStatus() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public CreateLocationRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public CreateLocationRequest(final UUID tenantId, final String region, final String subcity, final String woreda, final String kebele, final String status) {
        this.tenantId = tenantId;
        this.region = region;
        this.subcity = subcity;
        this.woreda = woreda;
        this.kebele = kebele;
        this.status = status;
    }
}
