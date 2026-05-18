package com.shebaledger.core.entity;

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
@Table(name = "members")
public class Member {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true)
    private String identityUserId;
    @Column(nullable = false, length = 150)
    private String fullName;
    @Column(nullable = false, length = 20, unique = true)
    private String phoneNumber;
    @Column(nullable = false)
    private Integer consistencyScore;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalSavings;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalShares;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberStatus status;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Language preferredLanguage;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private VSLAGroup group;
    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL)
    private List<Loan> loans;
    @CreationTimestamp
    private Instant createdAt;
    @UpdateTimestamp
    private Instant updatedAt;


    public enum MemberStatus {
        ACTIVE, SUSPENDED, EXITED;
    }


    public enum Language {
        AMHARIC, OROMO, TIGRINYA, ENGLISH;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static Integer $default$consistencyScore() {
        return 50;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static BigDecimal $default$totalSavings() {
        return BigDecimal.ZERO;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static BigDecimal $default$totalShares() {
        return BigDecimal.ZERO;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static MemberStatus $default$status() {
        return MemberStatus.ACTIVE;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static Language $default$preferredLanguage() {
        return Language.AMHARIC;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static List<Loan> $default$loans() {
        return new ArrayList<>();
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class MemberBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID id;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String identityUserId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String fullName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String phoneNumber;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean consistencyScore$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Integer consistencyScore$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean totalSavings$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal totalSavings$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean totalShares$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal totalShares$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean status$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private MemberStatus status$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean preferredLanguage$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Language preferredLanguage$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private VSLAGroup group;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean loans$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private List<Loan> loans$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant updatedAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        MemberBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder id(final UUID id) {
            this.id = id;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder identityUserId(final String identityUserId) {
            this.identityUserId = identityUserId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder fullName(final String fullName) {
            this.fullName = fullName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder phoneNumber(final String phoneNumber) {
            this.phoneNumber = phoneNumber;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder consistencyScore(final Integer consistencyScore) {
            this.consistencyScore$value = consistencyScore;
            consistencyScore$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder totalSavings(final BigDecimal totalSavings) {
            this.totalSavings$value = totalSavings;
            totalSavings$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder totalShares(final BigDecimal totalShares) {
            this.totalShares$value = totalShares;
            totalShares$set = true;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder status(final MemberStatus status) {
            this.status$value = status;
            status$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder preferredLanguage(final Language preferredLanguage) {
            this.preferredLanguage$value = preferredLanguage;
            preferredLanguage$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder group(final VSLAGroup group) {
            this.group = group;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder loans(final List<Loan> loans) {
            this.loans$value = loans;
            loans$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member.MemberBuilder updatedAt(final Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Member build() {
            Integer consistencyScore$value = this.consistencyScore$value;
            if (!this.consistencyScore$set) consistencyScore$value = Member.$default$consistencyScore();
            BigDecimal totalSavings$value = this.totalSavings$value;
            if (!this.totalSavings$set) totalSavings$value = Member.$default$totalSavings();
            BigDecimal totalShares$value = this.totalShares$value;
            if (!this.totalShares$set) totalShares$value = Member.$default$totalShares();
            MemberStatus status$value = this.status$value;
            if (!this.status$set) status$value = Member.$default$status();
            Language preferredLanguage$value = this.preferredLanguage$value;
            if (!this.preferredLanguage$set) preferredLanguage$value = Member.$default$preferredLanguage();
            List<Loan> loans$value = this.loans$value;
            if (!this.loans$set) loans$value = Member.$default$loans();
            return new Member(this.id, this.identityUserId, this.fullName, this.phoneNumber, consistencyScore$value, totalSavings$value, totalShares$value, status$value, preferredLanguage$value, this.group, loans$value, this.createdAt, this.updatedAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "Member.MemberBuilder(id=" + this.id + ", identityUserId=" + this.identityUserId + ", fullName=" + this.fullName + ", phoneNumber=" + this.phoneNumber + ", consistencyScore$value=" + this.consistencyScore$value + ", totalSavings$value=" + this.totalSavings$value + ", totalShares$value=" + this.totalShares$value + ", status$value=" + this.status$value + ", preferredLanguage$value=" + this.preferredLanguage$value + ", group=" + this.group + ", loans$value=" + this.loans$value + ", createdAt=" + this.createdAt + ", updatedAt=" + this.updatedAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static Member.MemberBuilder builder() {
        return new Member.MemberBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getId() {
        return this.id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getIdentityUserId() {
        return this.identityUserId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getFullName() {
        return this.fullName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getPhoneNumber() {
        return this.phoneNumber;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Integer getConsistencyScore() {
        return this.consistencyScore;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getTotalSavings() {
        return this.totalSavings;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getTotalShares() {
        return this.totalShares;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public MemberStatus getStatus() {
        return this.status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Language getPreferredLanguage() {
        return this.preferredLanguage;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public VSLAGroup getGroup() {
        return this.group;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public List<Loan> getLoans() {
        return this.loans;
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
    public void setIdentityUserId(final String identityUserId) {
        this.identityUserId = identityUserId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setFullName(final String fullName) {
        this.fullName = fullName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPhoneNumber(final String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setConsistencyScore(final Integer consistencyScore) {
        this.consistencyScore = consistencyScore;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalSavings(final BigDecimal totalSavings) {
        this.totalSavings = totalSavings;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalShares(final BigDecimal totalShares) {
        this.totalShares = totalShares;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStatus(final MemberStatus status) {
        this.status = status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPreferredLanguage(final Language preferredLanguage) {
        this.preferredLanguage = preferredLanguage;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroup(final VSLAGroup group) {
        this.group = group;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setLoans(final List<Loan> loans) {
        this.loans = loans;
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
    public Member() {
        this.consistencyScore = Member.$default$consistencyScore();
        this.totalSavings = Member.$default$totalSavings();
        this.totalShares = Member.$default$totalShares();
        this.status = Member.$default$status();
        this.preferredLanguage = Member.$default$preferredLanguage();
        this.loans = Member.$default$loans();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Member(final UUID id, final String identityUserId, final String fullName, final String phoneNumber, final Integer consistencyScore, final BigDecimal totalSavings, final BigDecimal totalShares, final MemberStatus status, final Language preferredLanguage, final VSLAGroup group, final List<Loan> loans, final Instant createdAt, final Instant updatedAt) {
        this.id = id;
        this.identityUserId = identityUserId;
        this.fullName = fullName;
        this.phoneNumber = phoneNumber;
        this.consistencyScore = consistencyScore;
        this.totalSavings = totalSavings;
        this.totalShares = totalShares;
        this.status = status;
        this.preferredLanguage = preferredLanguage;
        this.group = group;
        this.loans = loans;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Convenience method used by fraud mapping code to obtain a transient balance snapshot
    public java.math.BigDecimal getBalanceSnapshot() {
        java.math.BigDecimal s = this.totalSavings == null ? java.math.BigDecimal.ZERO : this.totalSavings;
        java.math.BigDecimal sh = this.totalShares == null ? java.math.BigDecimal.ZERO : this.totalShares;
        return s.add(sh);
    }
}
