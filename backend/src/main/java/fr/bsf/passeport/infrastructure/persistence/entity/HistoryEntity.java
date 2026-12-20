package fr.bsf.passeport.infrastructure.persistence.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import fr.bsf.passeport.domain.model.HistoryAction;
import fr.bsf.passeport.domain.model.HistoryObjectType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Table history: trace of every change, append only.
 * Hibernate never updates it (@Immutable) and the database refuses UPDATE and DELETE (trigger).
 * No setters: an entry is fully built by its constructor.
 */
@Entity
@Immutable
@Table(name = "history")
public class HistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private HistoryObjectType objectType;

    /** No foreign key: the object can be in several tables, and a withdrawn proof no longer exists. */
    @Column(nullable = false)
    private UUID objectId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private HistoryAction action;

    /** Empty for a system action. */
    private UUID authorId;

    /** Name copied at action time, or "Système". */
    @Column(nullable = false, length = 201)
    private String authorName;

    @Column(nullable = false)
    private Instant actionAt;

    @Column(length = 25)
    private String oldStatus;

    @Column(length = 25)
    private String newStatus;

    @Column(columnDefinition = "text")
    private String reason;

    /** Content of the proof before an update, a complement or a withdrawal (JSON). */
    @JdbcTypeCode(SqlTypes.JSON)
    private String previousData;

    protected HistoryEntity() {
        // for JPA
    }

    public HistoryEntity(HistoryObjectType objectType, UUID objectId, HistoryAction action,
            UUID authorId, String authorName, Instant actionAt,
            String oldStatus, String newStatus, String reason, String previousData) {
        this.objectType = objectType;
        this.objectId = objectId;
        this.action = action;
        this.authorId = authorId;
        this.authorName = authorName;
        this.actionAt = actionAt;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.reason = reason;
        this.previousData = previousData;
    }

    public UUID getId() {
        return id;
    }

    public HistoryObjectType getObjectType() {
        return objectType;
    }

    public UUID getObjectId() {
        return objectId;
    }

    public HistoryAction getAction() {
        return action;
    }

    public UUID getAuthorId() {
        return authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public Instant getActionAt() {
        return actionAt;
    }

    public String getOldStatus() {
        return oldStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public String getReason() {
        return reason;
    }

    public String getPreviousData() {
        return previousData;
    }
}