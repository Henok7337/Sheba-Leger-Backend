package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "meetings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeetingSession {

    public enum MeetingStatus {
        IN_PROGRESS,
        CLOSED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private VSLAGroup group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "secretary_member_id")
    private Member secretary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chairperson_member_id")
    private Member chairperson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "treasurer_member_id")
    private Member treasurer;

    private Instant scheduledAt;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant closedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeetingStatus status;

    @Column(nullable = false)
    private Boolean confirmedStart;

    @Column(length = 500)
    private String closeNote;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}

