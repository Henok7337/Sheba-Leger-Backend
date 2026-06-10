package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.UpdateNotificationPreferencesRequest;
import com.shebaledger.core.dto.response.NotificationLandingResponse;
import com.shebaledger.core.dto.response.NotificationPreferencesCatalogResponse;
import com.shebaledger.core.dto.response.NotificationPreferencesResponse;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.NotificationPreference;
import com.shebaledger.core.repository.MemberRepository;
import com.shebaledger.core.repository.NotificationPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationPreferenceService {

    private final MemberRepository memberRepository;
    private final NotificationPreferenceRepository preferenceRepository;

    @Transactional
    public NotificationPreferencesResponse getPreferences(String identityUserId) {
        UUID preferenceKey = resolvePreferenceKey(identityUserId);
        NotificationPreference preference = preferenceRepository.findByMemberId(preferenceKey)
                .orElseGet(() -> preferenceRepository.save(defaultPreferences(preferenceKey)));
        return toResponse(preference);
    }

    @Transactional
    public NotificationPreferencesResponse updatePreferences(String identityUserId, UpdateNotificationPreferencesRequest req) {
        UUID preferenceKey = resolvePreferenceKey(identityUserId);
        NotificationPreference preference = preferenceRepository.findByMemberId(preferenceKey)
                .orElseGet(() -> defaultPreferences(preferenceKey));
        preference.setEmailNotifications(Boolean.TRUE.equals(req.emailNotifications()));
        preference.setSmsNotifications(Boolean.TRUE.equals(req.smsNotifications()));
        preference.setFraudAlerts(Boolean.TRUE.equals(req.fraudAlerts()));
        preference.setWeeklySummaryReports(Boolean.TRUE.equals(req.weeklySummaryReports()));
        return toResponse(preferenceRepository.save(preference));
    }

    @Transactional
    public NotificationPreferencesResponse updateSmsMasterPreference(String identityUserId, Boolean enabled) {
        UUID preferenceKey = resolvePreferenceKey(identityUserId);
        NotificationPreference preference = preferenceRepository.findByMemberId(preferenceKey)
                .orElseGet(() -> defaultPreferences(preferenceKey));
        preference.setSmsNotifications(Boolean.TRUE.equals(enabled));
        return toResponse(preferenceRepository.save(preference));
    }

    @Transactional
    public NotificationLandingResponse getLanding(String identityUserId) {
        return new NotificationLandingResponse(getPreferences(identityUserId), catalog());
    }

    public NotificationPreferencesCatalogResponse catalog() {
        return new NotificationPreferencesCatalogResponse(
                "Notification Preferences",
                "Choose how you want to receive updates and alerts",
                java.util.List.of(
                        new NotificationPreferencesCatalogResponse.NotificationPreferenceOption(
                                "EMAIL_NOTIFICATIONS",
                                "Email Notifications",
                                "Receive notifications via email for important updates"
                        ),
                        new NotificationPreferencesCatalogResponse.NotificationPreferenceOption(
                                "SMS_NOTIFICATIONS",
                                "SMS Notifications",
                                "Receive SMS alerts for critical system events"
                        ),
                        new NotificationPreferencesCatalogResponse.NotificationPreferenceOption(
                                "FRAUD_ALERTS",
                                "Fraud Alerts",
                                "Get immediate alerts when suspicious activity is detected"
                        ),
                        new NotificationPreferencesCatalogResponse.NotificationPreferenceOption(
                                "WEEKLY_SUMMARY_REPORTS",
                                "Weekly Summary Reports",
                                "Receive weekly digest of group activities and financial summaries"
                        )
                )
        );
    }

    /**
     * Preferences are keyed by the member id when the authenticated user has a
     * Member record. Admin users (e.g. SUPER_ADMIN) have no Member row, so a
     * stable UUID derived from their identity user id is used instead.
     */
    private UUID resolvePreferenceKey(String identityUserId) {
        if (identityUserId == null || identityUserId.isBlank()) {
            throw new IllegalArgumentException("Authenticated identity user id is required");
        }
        return memberRepository.findByIdentityUserId(identityUserId)
                .map(Member::getId)
                .orElseGet(() -> {
                    try {
                        return UUID.fromString(identityUserId);
                    } catch (IllegalArgumentException ex) {
                        return UUID.nameUUIDFromBytes(identityUserId.getBytes(StandardCharsets.UTF_8));
                    }
                });
    }

    private NotificationPreference defaultPreferences(UUID preferenceKey) {
        return NotificationPreference.builder()
                .memberId(preferenceKey)
                .emailNotifications(false)
                .smsNotifications(false)
                .fraudAlerts(false)
                .weeklySummaryReports(false)
                .build();
    }

    private NotificationPreferencesResponse toResponse(NotificationPreference preference) {
        return new NotificationPreferencesResponse(
                preference.getId(),
                preference.getMemberId(),
                preference.isEmailNotifications(),
                preference.isSmsNotifications(),
                preference.isFraudAlerts(),
                preference.isWeeklySummaryReports(),
                preference.getCreatedAt(),
                preference.getUpdatedAt()
        );
    }
}

