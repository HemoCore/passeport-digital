package fr.bsf.passeport.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.bsf.passeport.infrastructure.persistence.entity.ProofEntity;

/**
 * Spring Data access to the proof table. Used only by the persistence adapters (infrastructure).
 */
public interface ProofJpaRepository extends JpaRepository<ProofEntity, UUID> {
}
