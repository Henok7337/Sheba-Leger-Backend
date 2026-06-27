package com.shebaledger.core.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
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
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Getter
@Setter
@Builder
@AllArgsConstructor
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

    @Builder.Default
    @Column(nullable = false)
    private Integer consistencyScore = 50;

    @Builder.Default
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalSavings = BigDecimal.ZERO;

    @Builder.Default
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalShares = BigDecimal.ZERO;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberStatus status = MemberStatus.ACTIVE;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Language preferredLanguage = Language.AMHARIC;

    @JsonBackReference("group-members")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private VSLAGroup group;

    @Builder.Default
    @JsonManagedReference("member-loans")
    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL)
    private List<Loan> loans = new ArrayList<>();

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    /**
     * JPA and direct {@code new Member()} construction apply the same field defaults the builder
     * applies via {@code @Builder.Default} (graph/sync services create members this way).
     */
    public Member() {
        this.consistencyScore = 50;
        this.totalSavings = BigDecimal.ZERO;
        this.totalShares = BigDecimal.ZERO;
        this.status = MemberStatus.ACTIVE;
        this.preferredLanguage = Language.AMHARIC;
        this.loans = new ArrayList<>();
    }

    public enum MemberStatus {
        ACTIVE, SUSPENDED, EXITED;
    }

    public enum Language {
        AMHARIC, OROMO, TIGRINYA, ENGLISH;
    }
}
