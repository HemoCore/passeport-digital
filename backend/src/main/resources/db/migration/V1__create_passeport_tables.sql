-- Passeport Digital: the 6 tables of the Passeport database (PDP-17).
-- Source: docs/mcd-mld.md (MLD, data dictionary and enumerations).
--
-- Users, projects and deliverables are referenced by their Portail UUID, skills by their
-- Référentiel code: these columns have no foreign key, the code checks them through the APIs.
-- Every date is a TIMESTAMPTZ stored in UTC. Every list of values is upper-case text with a CHECK.

-- ---------------------------------------------------------------------------------------------
-- GOAL: where an apprentice stands on a skill targeted by a project.
-- ---------------------------------------------------------------------------------------------
CREATE TABLE goal (
    id            UUID         NOT NULL DEFAULT gen_random_uuid(),
    apprentice_id UUID         NOT NULL,
    project_id    UUID         NOT NULL,
    skill_code    VARCHAR(64)  NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'TARGETED',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT pk_goal PRIMARY KEY (id),
    CONSTRAINT uq_goal_apprentice_project_skill UNIQUE (apprentice_id, project_id, skill_code),
    CONSTRAINT ck_goal_status CHECK (status IN ('TARGETED', 'IN_PROGRESS', 'ACQUIRED'))
);

-- ---------------------------------------------------------------------------------------------
-- PROOF: link submitted by an apprentice for a project (no file is stored).
-- ---------------------------------------------------------------------------------------------
CREATE TABLE proof (
    id             UUID          NOT NULL DEFAULT gen_random_uuid(),
    apprentice_id  UUID          NOT NULL,
    project_id     UUID          NOT NULL,
    deliverable_id UUID,
    proof_type     VARCHAR(20)   NOT NULL,
    url            VARCHAR(2048) NOT NULL,
    contribution   TEXT          NOT NULL,
    submitted_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    modified_at    TIMESTAMPTZ,

    CONSTRAINT pk_proof PRIMARY KEY (id),
    -- A deliverable is claimed at most once by each apprentice (several NULLs are allowed).
    CONSTRAINT uq_proof_apprentice_deliverable UNIQUE (apprentice_id, deliverable_id),
    CONSTRAINT ck_proof_type CHECK (proof_type IN ('CODE', 'DOCUMENT', 'VIDEO', 'CODE_REVIEW', 'PRESENTATION', 'OTHER')),
    CONSTRAINT ck_proof_url CHECK (url ~* '^https?://'),
    CONSTRAINT ck_proof_contribution_not_blank CHECK (btrim(contribution) <> '')
);

CREATE INDEX ix_proof_project ON proof (project_id);

-- ---------------------------------------------------------------------------------------------
-- PROOF_SKILL: the decision, skill by skill.
-- ---------------------------------------------------------------------------------------------
CREATE TABLE proof_skill (
    id             UUID         NOT NULL DEFAULT gen_random_uuid(),
    proof_id       UUID         NOT NULL,
    skill_code     VARCHAR(64)  NOT NULL,
    status         VARCHAR(25)  NOT NULL DEFAULT 'PENDING',
    validator_id   UUID,
    validator_name VARCHAR(201),
    comment        TEXT,
    decided_at     TIMESTAMPTZ,
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- Optimistic locking: the first decision saved wins.
    version        INTEGER      NOT NULL DEFAULT 0,

    CONSTRAINT pk_proof_skill PRIMARY KEY (id),
    -- No cascade: a proof with decisions is never deleted. The code removes the lines of a
    -- withdrawn proof (no decision yet) before the proof itself.
    CONSTRAINT fk_proof_skill_proof FOREIGN KEY (proof_id) REFERENCES proof (id),
    CONSTRAINT uq_proof_skill_proof_skill UNIQUE (proof_id, skill_code),
    CONSTRAINT ck_proof_skill_status CHECK (status IN ('PENDING', 'CHANGES_REQUESTED', 'VALIDATED', 'REJECTED')),
    -- A decision always has its validator and its date.
    CONSTRAINT ck_proof_skill_decision_complete CHECK (
        status NOT IN ('VALIDATED', 'REJECTED', 'CHANGES_REQUESTED')
        OR (validator_id IS NOT NULL AND validator_name IS NOT NULL AND decided_at IS NOT NULL)
    ),
    -- A rejection or a request for changes always has its reason.
    CONSTRAINT ck_proof_skill_comment_required CHECK (
        status NOT IN ('REJECTED', 'CHANGES_REQUESTED') OR comment IS NOT NULL
    ),
    CONSTRAINT ck_proof_skill_comment_not_blank CHECK (comment IS NULL OR btrim(comment) <> ''),
    CONSTRAINT ck_proof_skill_version CHECK (version >= 0)
);

-- Proofs waiting for a decision (validator's to-do list).
CREATE INDEX ix_proof_skill_pending ON proof_skill (proof_id) WHERE status = 'PENDING';

-- ---------------------------------------------------------------------------------------------
-- HISTORY: trace of every change, append only.
-- ---------------------------------------------------------------------------------------------
CREATE TABLE history (
    id            UUID         NOT NULL DEFAULT gen_random_uuid(),
    object_type   VARCHAR(30)  NOT NULL,
    -- No foreign key: the object can be in several tables, and a withdrawn proof no longer exists.
    object_id     UUID         NOT NULL,
    action        VARCHAR(30)  NOT NULL,
    author_id     UUID,
    author_name   VARCHAR(201) NOT NULL,
    action_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    old_status    VARCHAR(25),
    new_status    VARCHAR(25),
    reason        TEXT,
    previous_data JSONB,

    CONSTRAINT pk_history PRIMARY KEY (id),
    CONSTRAINT ck_history_object_type CHECK (object_type IN ('PROOF', 'PROOF_SKILL', 'GOAL')),
    CONSTRAINT ck_history_action CHECK (action IN ('CREATE', 'UPDATE', 'WITHDRAW', 'STATUS_CHANGE'))
);

CREATE INDEX ix_history_object ON history (object_type, object_id, action_at);

-- History is never modified nor deleted.
CREATE FUNCTION prevent_history_change() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    RAISE EXCEPTION 'history is append-only: % is not allowed', TG_OP;
END;
$$;

CREATE TRIGGER tr_history_append_only
    BEFORE UPDATE OR DELETE ON history
    FOR EACH ROW EXECUTE FUNCTION prevent_history_change();

-- ---------------------------------------------------------------------------------------------
-- NOTIFICATION_PREFERENCE: e-mails each user chooses to receive.
-- ---------------------------------------------------------------------------------------------
CREATE TABLE notification_preference (
    user_id    UUID        NOT NULL,
    email_type VARCHAR(30) NOT NULL,
    active     BOOLEAN     NOT NULL DEFAULT TRUE,

    CONSTRAINT pk_notification_preference PRIMARY KEY (user_id, email_type),
    CONSTRAINT ck_notification_preference_email_type
        CHECK (email_type IN ('PROOF_VALIDATED', 'CHANGES_REQUESTED', 'PROOF_REJECTED', 'NEW_PROOF'))
);

-- ---------------------------------------------------------------------------------------------
-- EMAIL_OUTBOX: e-mails to send (technical table, not in the MCD).
-- ---------------------------------------------------------------------------------------------
CREATE TABLE email_outbox (
    id              UUID         NOT NULL DEFAULT gen_random_uuid(),
    recipient_email VARCHAR(255) NOT NULL,
    subject         VARCHAR(255) NOT NULL,
    body            TEXT         NOT NULL,
    email_type      VARCHAR(30)  NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    attempts        INTEGER      NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    sent_at         TIMESTAMPTZ,
    last_error      TEXT,

    CONSTRAINT pk_email_outbox PRIMARY KEY (id),
    CONSTRAINT ck_email_outbox_recipient_email CHECK (recipient_email ~ '^[^@[:space:]]+@[^@[:space:]]+$'),
    CONSTRAINT ck_email_outbox_email_type
        CHECK (email_type IN ('PROOF_VALIDATED', 'CHANGES_REQUESTED', 'PROOF_REJECTED', 'NEW_PROOF')),
    CONSTRAINT ck_email_outbox_status CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    CONSTRAINT ck_email_outbox_attempts CHECK (attempts >= 0)
);

-- E-mails still to send, oldest first.
CREATE INDEX ix_email_outbox_pending ON email_outbox (created_at) WHERE status = 'PENDING';