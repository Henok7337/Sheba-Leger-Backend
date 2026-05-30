package com.shebaledger.core.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "loans")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Loan {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @JsonBackReference("member-loans")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meeting_id")
    private Meeting meeting;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal principal;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal interestAccrued;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amountRepaid;
    private Instant dueDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanStatus status;
    private Integer riskScore;
    @Column(length = 500)
    private String riskJustification;
    @CreationTimestamp
    private Instant createdAt;
    @UpdateTimestamp
    private Instant updatedAt;


    public enum LoanStatus {
        PENDING, ACTIVE, PAID, OVERDUE, DEFAULTED, REJECTED;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static BigDecimal $default$interestAccrued() {
        return BigDecimal.ZERO;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static BigDecimal $default$amountRepaid() {
        return BigDecimal.ZERO;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static LoanStatus $default$status() {
        return LoanStatus.PENDING;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class LoanBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID id;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Member member;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal principal;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean interestAccrued$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal interestAccrued$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean amountRepaid$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal amountRepaid$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant dueDate;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean status$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private LoanStatus status$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Integer riskScore;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String riskJustification;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant updatedAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        LoanBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder id(final UUID id) {
            this.id = id;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder member(final Member member) {
            this.member = member;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder principal(final BigDecimal principal) {
            this.principal = principal;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder interestAccrued(final BigDecimal interestAccrued) {
            this.interestAccrued$value = interestAccrued;
            interestAccrued$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder amountRepaid(final BigDecimal amountRepaid) {
            this.amountRepaid$value = amountRepaid;
            amountRepaid$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder dueDate(final Instant dueDate) {
            this.dueDate = dueDate;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder status(final LoanStatus status) {
            this.status$value = status;
            status$set = true;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder riskScore(final Integer riskScore) {
            this.riskScore = riskScore;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder riskJustification(final String riskJustification) {
            this.riskJustification = riskJustification;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan.LoanBuilder updatedAt(final Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Loan build() {
            BigDecimal interestAccrued$value = this.interestAccrued$value;
            if (!this.interestAccrued$set) interestAccrued$value = Loan.$default$interestAccrued();
            BigDecimal amountRepaid$value = this.amountRepaid$value;
            if (!this.amountRepaid$set) amountRepaid$value = Loan.$default$amountRepaid();
            LoanStatus status$value = this.status$value;
            if (!this.status$set) status$value = Loan.$default$status();
            return new Loan(this.id, this.member, this.principal, interestAccrued$value, amountRepaid$value, this.dueDate, status$value, this.riskScore, this.riskJustification, this.createdAt, this.updatedAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "Loan.LoanBuilder(id=" + this.id + ", member=" + this.member + ", principal=" + this.principal + ", interestAccrued$value=" + this.interestAccrued$value + ", amountRepaid$value=" + this.amountRepaid$value + ", dueDate=" + this.dueDate + ", status$value=" + this.status$value + ", riskScore=" + this.riskScore + ", riskJustification=" + this.riskJustification + ", createdAt=" + this.createdAt + ", updatedAt=" + this.updatedAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static Loan.LoanBuilder builder() {
        return new Loan.LoanBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getId() {
        return this.id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Member getMember() {
        return this.member;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getPrincipal() {
        return this.principal;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getInterestAccrued() {
        return this.interestAccrued;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getAmountRepaid() {
        return this.amountRepaid;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getDueDate() {
        return this.dueDate;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public LoanStatus getStatus() {
        return this.status;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Integer getRiskScore() {
        return this.riskScore;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getRiskJustification() {
        return this.riskJustification;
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
    public void setMember(final Member member) {
        this.member = member;
    }

    public Meeting getMeeting() {
        return this.meeting;
    }

    public void setMeeting(final Meeting meeting) {
        this.meeting = meeting;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPrincipal(final BigDecimal principal) {
        this.principal = principal;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setInterestAccrued(final BigDecimal interestAccrued) {
        this.interestAccrued = interestAccrued;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAmountRepaid(final BigDecimal amountRepaid) {
        this.amountRepaid = amountRepaid;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDueDate(final Instant dueDate) {
        this.dueDate = dueDate;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStatus(final LoanStatus status) {
        this.status = status;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setRiskScore(final Integer riskScore) {
        this.riskScore = riskScore;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setRiskJustification(final String riskJustification) {
        this.riskJustification = riskJustification;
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
    public Loan() {
        this.interestAccrued = Loan.$default$interestAccrued();
        this.amountRepaid = Loan.$default$amountRepaid();
        this.status = Loan.$default$status();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Loan(final UUID id, final Member member, final BigDecimal principal, final BigDecimal interestAccrued, final BigDecimal amountRepaid, final Instant dueDate, final LoanStatus status, final Integer riskScore, final String riskJustification, final Instant createdAt, final Instant updatedAt) {
        this.id = id;
        this.member = member;
        this.principal = principal;
        this.interestAccrued = interestAccrued;
        this.amountRepaid = amountRepaid;
        this.dueDate = dueDate;
        this.status = status;
        this.riskScore = riskScore;
        this.riskJustification = riskJustification;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
