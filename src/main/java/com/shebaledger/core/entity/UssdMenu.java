package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ussd_menus")
public class UssdMenu {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, length = 100)
    private String menuKey;
    @Column(nullable = false, length = 40)
    private String menuCode;
    @Column(nullable = false, length = 300)
    private String displayText;
    @Column(nullable = false)
    private Boolean active;
    @Column(nullable = false)
    private Integer sortOrder;

    @Column(length = 100)
    private String parentMenuKey;
    @CreationTimestamp
    private Instant createdAt;

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static Boolean $default$active() {
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static Integer $default$sortOrder() {
        return 0;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class UssdMenuBuilder {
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
        private boolean active$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Boolean active$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean sortOrder$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Integer sortOrder$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String parentMenuKey;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        UssdMenuBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenu.UssdMenuBuilder id(final UUID id) {
            this.id = id;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenu.UssdMenuBuilder menuKey(final String menuKey) {
            this.menuKey = menuKey;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenu.UssdMenuBuilder menuCode(final String menuCode) {
            this.menuCode = menuCode;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenu.UssdMenuBuilder displayText(final String displayText) {
            this.displayText = displayText;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenu.UssdMenuBuilder active(final Boolean active) {
            this.active$value = active;
            active$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenu.UssdMenuBuilder sortOrder(final Integer sortOrder) {
            this.sortOrder$value = sortOrder;
            sortOrder$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenu.UssdMenuBuilder parentMenuKey(final String parentMenuKey) {
            this.parentMenuKey = parentMenuKey;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenu.UssdMenuBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdMenu build() {
            Boolean active$value = this.active$value;
            if (!this.active$set) active$value = UssdMenu.$default$active();
            Integer sortOrder$value = this.sortOrder$value;
            if (!this.sortOrder$set) sortOrder$value = UssdMenu.$default$sortOrder();
            return new UssdMenu(this.id, this.menuKey, this.menuCode, this.displayText, active$value, sortOrder$value, this.parentMenuKey, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "UssdMenu.UssdMenuBuilder(id=" + this.id + ", menuKey=" + this.menuKey + ", menuCode=" + this.menuCode + ", displayText=" + this.displayText + ", active$value=" + this.active$value + ", sortOrder$value=" + this.sortOrder$value + ", parentMenuKey=" + this.parentMenuKey + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static UssdMenu.UssdMenuBuilder builder() {
        return new UssdMenu.UssdMenuBuilder();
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
    public Boolean getActive() {
        return this.active;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Integer getSortOrder() {
        return this.sortOrder;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getParentMenuKey() {
        return this.parentMenuKey;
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
    public void setActive(final Boolean active) {
        this.active = active;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSortOrder(final Integer sortOrder) {
        this.sortOrder = sortOrder;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setParentMenuKey(final String parentMenuKey) {
        this.parentMenuKey = parentMenuKey;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UssdMenu() {
        this.active = UssdMenu.$default$active();
        this.sortOrder = UssdMenu.$default$sortOrder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UssdMenu(final UUID id, final String menuKey, final String menuCode, final String displayText, final Boolean active, final Integer sortOrder, final String parentMenuKey, final Instant createdAt) {
        this.id = id;
        this.menuKey = menuKey;
        this.menuCode = menuCode;
        this.displayText = displayText;
        this.active = active;
        this.sortOrder = sortOrder;
        this.parentMenuKey = parentMenuKey;
        this.createdAt = createdAt;
    }
}
