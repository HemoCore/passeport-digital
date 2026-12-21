package fr.bsf.passeport.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Table notification_preference: whether a user receives a kind of e-mail.
 * user_id is a Portail UUID (no foreign key). The default when there is no row depends on
 * the role (e.g. the head of studies only gets NEW_PROOF e-mails if she turns them on).
 */
@Entity
@Table(name = "notification_preference")
public class NotificationPreferenceEntity {

    @EmbeddedId
    private NotificationPreferenceId id;

    @Column(nullable = false)
    private boolean active = true;

    protected NotificationPreferenceEntity() {
        // for JPA
    }

    public NotificationPreferenceEntity(NotificationPreferenceId id, boolean active) {
        this.id = id;
        this.active = active;
    }

    public NotificationPreferenceId getId() {
        return id;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}