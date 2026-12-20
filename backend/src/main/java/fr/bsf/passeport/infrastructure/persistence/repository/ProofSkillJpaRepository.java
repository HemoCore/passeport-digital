package fr.bsf.passeport.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.bsf.passeport.infrastructure.persistence.entity.ProofSkillEntity;

/**
 * Spring Data access to the proof_skill table. Used only by the persistence adapters (infrastructure).
 */
public interface ProofSkillJpaRepository extends JpaRepository<ProofSkillEntity, UUID> {
}
