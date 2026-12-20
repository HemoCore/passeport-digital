package fr.bsf.passeport.infrastructure.persistence.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import fr.bsf.passeport.domain.model.ProofType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/**
 * Table proof: link submitted by an apprentice for a project (no file is stored).
 * apprentice_id, project_id and deliverable_id are Portail UUIDs (no foreign key).
 */
@Entity
@Table(name = "proof")
public class ProofEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID apprenticeId;

    @Column(nullable = false)
    private UUID projectId;

    /** Set when the proof comes from a claimed deliverable. */
    private UUID deliverableId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProofType proofType;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(nullable = false, columnDefinition = "text")
    private String contribution;

    @Column(nullable = false)
    private Instant submittedAt;

    private Instant modifiedAt;

    /**
     * Skills covered by the proof. No cascade: a withdrawn proof has its lines deleted
     * explicitly first (see CONCEPTION.md, "Retrait d'une preuve").
     */
    @OneToMany(mappedBy = "proof")
    private List<ProofSkillEntity> skills = new ArrayList<>();

    public ProofEntity() {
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

    public UUID getDeliverableId() {
        return deliverableId;
    }

    public void setDeliverableId(UUID deliverableId) {
        this.deliverableId = deliverableId;
    }

    public ProofType getProofType() {
        return proofType;
    }

    public void setProofType(ProofType proofType) {
        this.proofType = proofType;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getContribution() {
        return contribution;
    }

    public void setContribution(String contribution) {
        this.contribution = contribution;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public Instant getModifiedAt() {
        return modifiedAt;
    }

    public void setModifiedAt(Instant modifiedAt) {
        this.modifiedAt = modifiedAt;
    }

    public List<ProofSkillEntity> getSkills() {
        return skills;
    }
}