package fr.bsf.passeport.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.bsf.passeport.infrastructure.persistence.entity.EmailOutboxEntity;

/**
 * Spring Data access to the email_outbox table. Used only by the persistence adapters (infrastructure).
 */
public interface EmailOutboxJpaRepository extends JpaRepository<EmailOutboxEntity, UUID> {
}
