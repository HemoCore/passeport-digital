package fr.bsf.passeport.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class DeliverableTest {

    private static final UUID CONTRIBUTOR = UUID.fromString("0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c");
    private static final UUID TEAMMATE_WHO_JOINED_LATER = UUID.fromString("5c1a2b3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d");

    @Test
    void deliverable_canBeClaimedOnlyByItsContributors() {
        Deliverable deliverable = deliverable(Set.of(CONTRIBUTOR));

        assertThat(deliverable.canBeClaimedBy(CONTRIBUTOR)).isTrue();
        assertThat(deliverable.canBeClaimedBy(TEAMMATE_WHO_JOINED_LATER)).isFalse();
    }

    @Test
    void contributors_cannotBeChangedAfterReading() {
        Set<UUID> contributors = new HashSet<>(Set.of(CONTRIBUTOR));
        Deliverable deliverable = deliverable(contributors);

        contributors.add(TEAMMATE_WHO_JOINED_LATER);

        assertThat(deliverable.canBeClaimedBy(TEAMMATE_WHO_JOINED_LATER)).isFalse();
    }

    private static Deliverable deliverable(Set<UUID> contributors) {
        return new Deliverable(UUID.randomUUID(), UUID.randomUUID(), "Maquettes", "https://exemple.test/maquettes",
                Instant.parse("2026-12-01T10:00:00Z"), 1, contributors);
    }
}
