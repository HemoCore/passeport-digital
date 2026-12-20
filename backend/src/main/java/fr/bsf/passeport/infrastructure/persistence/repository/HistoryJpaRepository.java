package fr.bsf.passeport.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.bsf.passeport.infrastructure.persistence.entity.HistoryEntity;

/**
 * Spring Data access to the history table. Used only by the persistence adapters (infrastructure).
 */
public interface HistoryJpaRepository extends JpaRepository<HistoryEntity, UUID> {
}
