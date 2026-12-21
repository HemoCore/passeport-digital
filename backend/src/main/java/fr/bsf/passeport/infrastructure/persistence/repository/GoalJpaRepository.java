package fr.bsf.passeport.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.bsf.passeport.infrastructure.persistence.entity.GoalEntity;

/**
 * Spring Data access to the goal table. Used only by the persistence adapters (infrastructure).
 */
public interface GoalJpaRepository extends JpaRepository<GoalEntity, UUID> {
}
