package fr.bsf.passeport.infrastructure.persistence.entity;

import java.util.UUID;

import fr.bsf.passeport.domain.model.EmailType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * Primary key of notification_preference: one preference per user and per e-mail type.
 */
@Embeddable
public record NotificationPreferenceId(
        @Column(name = "user_id", nullable = false)
        UUID userId,

        @Enumerated(EnumType.STRING)
        @Column(name = "email_type", nullable = false, length = 30)
        EmailType emailType) {
}