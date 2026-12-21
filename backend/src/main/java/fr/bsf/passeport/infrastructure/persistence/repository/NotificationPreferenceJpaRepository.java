package fr.bsf.passeport.infrastructure.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.bsf.passeport.infrastructure.persistence.entity.NotificationPreferenceEntity;
import fr.bsf.passeport.infrastructure.persistence.entity.NotificationPreferenceId;

/**
 * Spring Data access to the notification_preference table. Used only by the persistence adapters (infrastructure).
 */
public interface NotificationPreferenceJpaRepository
        extends JpaRepository<NotificationPreferenceEntity, NotificationPreferenceId> {
}
