package fr.bsf.passeport.infrastructure.persistence.entity;

import java.time.Instant;
import java.util.UUID;

import fr.bsf.passeport.domain.model.GoalStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Table goal: where an apprentice stands on a skill targeted by a project.
 * apprentice_id and project_id are Portail UUIDs, skill_code a Référentiel code (no foreign key).
 */
@Entity
@Table(name = "goal")
public class GoalEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID apprenticeId;

    @Column(nullable = false)
    private UUID projectId;

    @Column(nullable = false, length = 64)
    private String skillCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GoalStatus status = GoalStatus.TARGETED;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public GoalEntity() {
        // required by JPA, also used by the persistence adapters
    }

    public UUID getId() {
        return id;
    }

    public UUID getApprenticeId() {
        return apprenticeId;
    }

    public void setApprenticeId(UUID apprenticeId) {
        this.apprenticeId = apprenticeId;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public void setProjectId(UUID projectId) {
        this.projectId = projectId;
    }

    public String getSkillCode() {
        return skillCode;
    }

    public void setSkillCode(String skillCode) {
        this.skillCode = skillCode;
    }

    public GoalStatus getStatus() {
        return status;
    }

    public void setStatus(GoalStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}