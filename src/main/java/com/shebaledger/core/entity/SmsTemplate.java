package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sms_templates")
@Getter
@Setter
@Builder
@AllArgsConstructor
public class SmsTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String templateName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TemplateType type;

    @Column(nullable = false, length = 1000)
    private String body;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    @Column(length = 200)
    private String description;

    @CreationTimestamp
    private Instant createdAt;

    /** Preserve the active default for JPA / {@code new SmsTemplate()} (see Loan for rationale). */
    public SmsTemplate() {
        this.active = true;
    }

    public enum TemplateType {
        MEETING_REMINDER, CONTRIBUTION_CONFIRM, LOAN_APPROVED, LOAN_REJECTED, REPAYMENT_REMINDER, SHARE_OUT_NOTIFY, FRAUD_ALERT, CUSTOM;
    }
}
