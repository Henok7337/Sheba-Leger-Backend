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
@Getter
@Setter
@Builder
@AllArgsConstructor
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

    @Builder.Default
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal interestAccrued = BigDecimal.ZERO;

    @Builder.Default
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amountRepaid = BigDecimal.ZERO;

    private Instant dueDate;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanStatus status = LoanStatus.PENDING;

    private Integer riskScore;

    @Column(length = 500)
    private String riskJustification;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    /**
     * JPA and direct {@code new Loan()} construction must still apply the same field defaults the
     * builder applies via {@code @Builder.Default} — Lombok does not populate those in a generated
     * no-args constructor, so this explicit one preserves that behavior (e.g. SyncIntegrity/meeting
     * loan creation relies on ZERO interest/repaid).
     */
    public Loan() {
        this.interestAccrued = BigDecimal.ZERO;
        this.amountRepaid = BigDecimal.ZERO;
        this.status = LoanStatus.PENDING;
    }

    public enum LoanStatus {
        PENDING, ACTIVE, PAID, OVERDUE, DEFAULTED, REJECTED;
    }
}
