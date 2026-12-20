package fr.bsf.passeport.infrastructure.persistence.entity;

import java.time.Instant;
import java.util.UUID;

import fr.bsf.passeport.domain.model.ProofSkillStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Table proof_skill: the decision on one skill of a proof.
 * skill_code is a Référentiel code and validator_id a Portail UUID (no foreign key).
 */
@Entity
@Table(name = "proof_skill")
public class ProofSkillEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proof_id", nullable = false)
    private ProofEntity proof;

    @Column(nullable = false, length = 64)
    private String skillCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private ProofSkillStatus status = ProofSkillStatus.PENDING;

    private UUID validatorId;

    /** Name copied at decision time, still readable after the person leaves. */
    @Column(length = 201)
    private String validatorName;

    @Column(columnDefinition = "text")
    private String comment;

    private Instant decidedAt;

    @Column(nullable = false)
    private Instant updatedAt;

    /** Optimistic locking: a decision saved on an outdated version fails, the first one wins. */
    @Version
    @Column(nullable = false)
    private int version;

    public ProofSkillEntity() {
        // required by JPA, also used by the persistence adapters
    }

    public UUID getId() {
        return id;
    }

    public ProofEntity getProof() {
        return proof;
    }

    public void setProof(ProofEntity proof) {
        this.proof = proof;
    }

    public String getSkillCode() {
        return skillCode;
    }

    public void setSkillCode(String skillCode) {
        this.skillCode = skillCode;
    }

    public ProofSkillStatus getStatus() {
        return status;
    }

    public void setStatus(ProofSkillStatus status) {
        this.status = status;
    }

    public UUID getValidatorId() {
        return validatorId;
    }

    public void setValidatorId(UUID validatorId) {
        this.validatorId = validatorId;
    }

    public String getValidatorName() {
        return validatorName;
    }

    public void setValidatorName(String validatorName) {
        this.validatorName = validatorName;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(Instant decidedAt) {
        this.decidedAt = decidedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getVersion() {
        return version;
    }
}