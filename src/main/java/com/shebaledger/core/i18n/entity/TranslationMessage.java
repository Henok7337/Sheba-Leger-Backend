package com.shebaledger.core.i18n.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "translation_messages",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"message_key", "locale"})
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TranslationMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "message_key", nullable = false)
    private String messageKey;

    @Column(name = "locale", nullable = false, length = 10)
    private String locale; // e.g., "en", "am", "om", "ti"

    @Column(name = "translated_value", nullable = false, columnDefinition = "TEXT")
    private String translatedValue;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
