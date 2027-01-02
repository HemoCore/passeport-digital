package fr.bsf.passeport.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class TeamMemberTest {

    private static final Instant ASSIGNED = Instant.parse("2026-09-01T08:00:00Z");

    @Test
    void member_isActiveUntilRemoved() {
        assertThat(new TeamMember(UUID.randomUUID(), "Développeur", ASSIGNED, null).isActive()).isTrue();
        assertThat(new TeamMember(UUID.randomUUID(), "Développeur", ASSIGNED,
                Instant.parse("2026-12-15T17:00:00Z")).isActive()).isFalse();
    }
}
