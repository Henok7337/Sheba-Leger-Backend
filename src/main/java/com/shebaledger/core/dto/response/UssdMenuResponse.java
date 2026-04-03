package com.shebaledger.core.dto.response;

import lombok.*;
import java.util.UUID;

public class UssdMenuResponse {
    private UUID id;
    private String menuKey;
    private String menuCode;
    private String displayText;
    private String parentMenuKey;
    private boolean active;
    private int sortOrder;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class UssdMenuResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID id;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String menuKey;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String menuCode;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String displayText;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String parentMenuKey;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean active;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private int sortOrder;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        UssdMenuResponseBuilder() {
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenuResponse.UssdMenuResponseBuilder id(final UUID id) {
            this.id = id;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenuResponse.UssdMenuResponseBuilder menuKey(final String menuKey) {
            this.menuKey = menuKey;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenuResponse.UssdMenuResponseBuilder menuCode(final String menuCode) {
            this.menuCode = menuCode;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenuResponse.UssdMenuResponseBuilder displayText(final String displayText) {
            this.displayText = displayText;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenuResponse.UssdMenuResponseBuilder parentMenuKey(final String parentMenuKey) {
            this.parentMenuKey = parentMenuKey;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenuResponse.UssdMenuResponseBuilder active(final boolean active) {
            this.active = active;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenuResponse.UssdMenuResponseBuilder sortOrder(final int sortOrder) {
            this.sortOrder = sortOrder;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenuResponse build() {
            return new UssdMenuResponse(this.id, this.menuKey, this.menuCode, this.displayText, this.parentMenuKey, this.active, this.sortOrder);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "UssdMenuResponse.UssdMenuResponseBuilder(id=" + this.id + ", menuKey=" + this.menuKey + ", menuCode=" + this.menuCode + ", displayText=" + this.displayText + ", parentMenuKey=" + this.parentMenuKey + ", active=" + this.active + ", sortOrder=" + this.sortOrder + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static UssdMenuResponse.UssdMenuResponseBuilder builder() {
        return new UssdMenuResponse.UssdMenuResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getId() {
        return this.id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getMenuKey() {
        return this.menuKey;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getMenuCode() {
        return this.menuCode;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getDisplayText() {
        return this.displayText;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getParentMenuKey() {
        return this.parentMenuKey;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean isActive() {
        return this.active;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int getSortOrder() {
        return this.sortOrder;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setId(final UUID id) {
        this.id = id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMenuKey(final String menuKey) {
        this.menuKey = menuKey;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMenuCode(final String menuCode) {
        this.menuCode = menuCode;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDisplayText(final String displayText) {
        this.displayText = displayText;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setParentMenuKey(final String parentMenuKey) {
        this.parentMenuKey = parentMenuKey;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActive(final boolean active) {
        this.active = active;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSortOrder(final int sortOrder) {
        this.sortOrder = sortOrder;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof UssdMenuResponse)) return false;
        final UssdMenuResponse other = (UssdMenuResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.isActive() != other.isActive()) return false;
        if (this.getSortOrder() != other.getSortOrder()) return false;
        final java.lang.Object this$id = this.getId();
        final java.lang.Object other$id = other.getId();
        if (this$id == null ? other$id != null : !this$id.equals(other$id)) return false;
        final java.lang.Object this$menuKey = this.getMenuKey();
        final java.lang.Object other$menuKey = other.getMenuKey();
        if (this$menuKey == null ? other$menuKey != null : !this$menuKey.equals(other$menuKey)) return false;
        final java.lang.Object this$menuCode = this.getMenuCode();
        final java.lang.Object other$menuCode = other.getMenuCode();
        if (this$menuCode == null ? other$menuCode != null : !this$menuCode.equals(other$menuCode)) return false;
        final java.lang.Object this$displayText = this.getDisplayText();
        final java.lang.Object other$displayText = other.getDisplayText();
        if (this$displayText == null ? other$displayText != null : !this$displayText.equals(other$displayText)) return false;
        final java.lang.Object this$parentMenuKey = this.getParentMenuKey();
        final java.lang.Object other$parentMenuKey = other.getParentMenuKey();
        if (this$parentMenuKey == null ? other$parentMenuKey != null : !this$parentMenuKey.equals(other$parentMenuKey)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof UssdMenuResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        result = result * PRIME + (this.isActive() ? 79 : 97);
        result = result * PRIME + this.getSortOrder();
        final java.lang.Object $id = this.getId();
        result = result * PRIME + ($id == null ? 43 : $id.hashCode());
        final java.lang.Object $menuKey = this.getMenuKey();
        result = result * PRIME + ($menuKey == null ? 43 : $menuKey.hashCode());
        final java.lang.Object $menuCode = this.getMenuCode();
        result = result * PRIME + ($menuCode == null ? 43 : $menuCode.hashCode());
        final java.lang.Object $displayText = this.getDisplayText();
        result = result * PRIME + ($displayText == null ? 43 : $displayText.hashCode());
        final java.lang.Object $parentMenuKey = this.getParentMenuKey();
        result = result * PRIME + ($parentMenuKey == null ? 43 : $parentMenuKey.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "UssdMenuResponse(id=" + this.getId() + ", menuKey=" + this.getMenuKey() + ", menuCode=" + this.getMenuCode() + ", displayText=" + this.getDisplayText() + ", parentMenuKey=" + this.getParentMenuKey() + ", active=" + this.isActive() + ", sortOrder=" + this.getSortOrder() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UssdMenuResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UssdMenuResponse(final UUID id, final String menuKey, final String menuCode, final String displayText, final String parentMenuKey, final boolean active, final int sortOrder) {
        this.id = id;
        this.menuKey = menuKey;
        this.menuCode = menuCode;
        this.displayText = displayText;
        this.parentMenuKey = parentMenuKey;
        this.active = active;
        this.sortOrder = sortOrder;
    }
}
