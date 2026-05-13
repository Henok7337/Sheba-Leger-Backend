package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Builder
@Data
public class ResolveAlertRequest {
    @NotBlank
    @Size(max = 500)
    private String resolutionNote;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class ResolveAlertRequestBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String resolutionNote;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        ResolveAlertRequestBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ResolveAlertRequest.ResolveAlertRequestBuilder resolutionNote(final String resolutionNote) {
            this.resolutionNote = resolutionNote;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ResolveAlertRequest build() {
            return new ResolveAlertRequest(this.resolutionNote);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "ResolveAlertRequest.ResolveAlertRequestBuilder(resolutionNote=" + this.resolutionNote + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static ResolveAlertRequest.ResolveAlertRequestBuilder builder() {
        return new ResolveAlertRequest.ResolveAlertRequestBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getResolutionNote() {
        return this.resolutionNote;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setResolutionNote(final String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof ResolveAlertRequest)) return false;
        final ResolveAlertRequest other = (ResolveAlertRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$resolutionNote = this.getResolutionNote();
        final java.lang.Object other$resolutionNote = other.getResolutionNote();
        if (this$resolutionNote == null ? other$resolutionNote != null : !this$resolutionNote.equals(other$resolutionNote)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof ResolveAlertRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $resolutionNote = this.getResolutionNote();
        result = result * PRIME + ($resolutionNote == null ? 43 : $resolutionNote.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "ResolveAlertRequest(resolutionNote=" + this.getResolutionNote() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ResolveAlertRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ResolveAlertRequest(final String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }
}
