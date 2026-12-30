package fr.bsf.passeport.infrastructure.client.referentiel;

import fr.bsf.passeport.domain.model.Skill;
import fr.bsf.passeport.domain.model.SkillStatus;
import fr.bsf.passeport.domain.port.SkillCatalog;
import fr.bsf.passeport.domain.port.SkillCatalogUnavailableException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class CachedSkillCatalogTest {

    private static final Duration TTL = Duration.ofMinutes(10);
    private static final Duration AFTER_TTL = Duration.ofMinutes(11);

    private static final Skill JAVA = skill("JAVA", SkillStatus.ACTIVE);
    private static final Skill SQL = skill("SQL", SkillStatus.ACTIVE);
    private static final Skill JQUERY = skill("JQUERY", SkillStatus.DEPRECATED);

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-24T10:00:00Z"));
    private final FakeReferentiel referentiel = new FakeReferentiel(List.of(JAVA, SQL), JQUERY);

    // Background reloads run in the calling thread, so that the tests stay deterministic
    private final CachedSkillCatalog catalog = new CachedSkillCatalog(referentiel, TTL, clock, Runnable::run);

    @Test
    void secondDisplay_doesNotCallTheApi() {
        catalog.findAll();
        List<Skill> skills = catalog.findAll();

        assertThat(skills).containsExactly(JAVA, SQL);
        assertThat(referentiel.findAllCalls).hasValue(1);
    }

    @Test
    void findByCode_readsTheCache_withTheCodeInUpperCase() {
        assertThat(catalog.findByCode(" java ")).contains(JAVA);
        assertThat(catalog.findByCode("SQL")).contains(SQL);

        assertThat(referentiel.findAllCalls).hasValue(1);
        assertThat(referentiel.findByCodeCalls).hasValue(0);
    }

    @Test
    void codeAbsentFromTheCache_isReadOnce_thenKept() {
        assertThat(catalog.findByCode("JQUERY")).contains(JQUERY);
        assertThat(catalog.findByCode("JQUERY")).contains(JQUERY);

        assertThat(referentiel.findByCodeCalls).hasValue(1);
    }

    @Test
    void unknownCode_returnsEmpty_andIsAskedOnlyOnce() {
        assertThat(catalog.findByCode("INCONNU")).isEmpty();
        assertThat(catalog.findByCode("INCONNU")).isEmpty();

        assertThat(referentiel.findByCodeCalls).hasValue(1);
    }

    @Test
    void unknownCode_isAskedAgainAfterAReload_inCaseItWasAddedSince() {
        assertThat(catalog.findByCode("NEW_SKILL")).isEmpty();
        Skill newSkill = skill("NEW_SKILL", SkillStatus.ACTIVE);
        referentiel.readableByCode.put("NEW_SKILL", newSkill);
        clock.advance(AFTER_TTL);
        catalog.findAll();

        assertThat(catalog.findByCode("NEW_SKILL")).contains(newSkill);
        assertThat(referentiel.findByCodeCalls).hasValue(2);
    }

    @Test
    void staleCache_isServedAtOnce_andReloadedInTheBackground() {
        catalog.findAll();
        referentiel.listed = List.of(JAVA, SQL, JQUERY);
        clock.advance(AFTER_TTL);

        assertThat(catalog.findAll()).containsExactly(JAVA, SQL);
        assertThat(catalog.findAll()).containsExactly(JAVA, JQUERY, SQL);
        assertThat(referentiel.findAllCalls).hasValue(2);
    }

    @Test
    void staleCache_andApiDown_servesTheOldCache() {
        catalog.findAll();
        referentiel.down = true;
        clock.advance(AFTER_TTL);

        assertThat(catalog.findAll()).containsExactly(JAVA, SQL);
        assertThat(catalog.findByCode("JAVA")).contains(JAVA);
    }

    @Test
    void afterAFailedReload_noCallForOneMinute() {
        catalog.findAll();
        referentiel.down = true;
        clock.advance(AFTER_TTL);
        catalog.findAll();
        assertThat(referentiel.findAllCalls).hasValue(2);

        clock.advance(Duration.ofSeconds(59));
        catalog.findAll();
        assertThat(referentiel.findAllCalls).hasValue(2);

        clock.advance(Duration.ofSeconds(2));
        catalog.findAll();
        assertThat(referentiel.findAllCalls).hasValue(3);
    }

    @Test
    void emptyCache_andApiDown_fails_thenFailsAtOnceForOneMinute() {
        referentiel.down = true;

        assertThatThrownBy(catalog::findAll).isInstanceOf(SkillCatalogUnavailableException.class);
        assertThatThrownBy(catalog::findAll).isInstanceOf(SkillCatalogUnavailableException.class);
        assertThat(referentiel.findAllCalls).hasValue(1);

        referentiel.down = false;
        clock.advance(Duration.ofSeconds(61));
        assertThat(catalog.findAll()).containsExactly(JAVA, SQL);
    }

    @Test
    void staleCache_andSlowApi_answersFromTheCacheWithoutWaiting() throws InterruptedException {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            CachedSkillCatalog realCatalog = new CachedSkillCatalog(referentiel, TTL, clock, executor);
            realCatalog.findAll();
            referentiel.slow();
            clock.advance(AFTER_TTL);

            assertTimeoutPreemptively(Duration.ofMillis(500), () -> {
                assertThat(realCatalog.findAll()).containsExactly(JAVA, SQL);
                assertThat(realCatalog.findByCode("SQL")).contains(SQL);
                assertThat(realCatalog.findAll()).containsExactly(JAVA, SQL);
            });

            // A single reload, still waiting for the API
            assertThat(referentiel.slowCallStarted.await(1, TimeUnit.SECONDS)).isTrue();
            assertThat(referentiel.findAllCalls).hasValue(2);
        } finally {
            referentiel.release();
            executor.shutdown();
            executor.awaitTermination(1, TimeUnit.SECONDS);
        }
    }

    @Test
    void warmUp_fillsTheCache() {
        catalog.warmUp();
        catalog.findAll();

        assertThat(referentiel.findAllCalls).hasValue(1);
    }

    @Test
    void warmUp_withApiDown_doesNotFail() {
        referentiel.down = true;

        catalog.warmUp();

        assertThat(referentiel.findAllCalls).hasValue(1);
    }

    private static Skill skill(String code, SkillStatus status) {
        return new Skill(code, code, "HARD_SKILL", "INFORMATIQUE", "Informatique", status);
    }

    /** Référentiel that can be put down or slowed down, and that counts its calls. */
    private static final class FakeReferentiel implements SkillCatalog {

        volatile List<Skill> listed;
        volatile boolean down;
        final AtomicInteger findAllCalls = new AtomicInteger();
        final AtomicInteger findByCodeCalls = new AtomicInteger();
        final CountDownLatch slowCallStarted = new CountDownLatch(1);
        private final Map<String, Skill> readableByCode = new ConcurrentHashMap<>();
        private volatile CountDownLatch slowGate;

        // onlyByCode: skills missing from the list but readable by their code (added since the last load)
        FakeReferentiel(List<Skill> listed, Skill... onlyByCode) {
            this.listed = listed;
            listed.forEach(skill -> readableByCode.put(skill.code(), skill));
            for (Skill skill : onlyByCode) {
                readableByCode.put(skill.code(), skill);
            }
        }

        void slow() {
            slowGate = new CountDownLatch(1);
        }

        void release() {
            if (slowGate != null) {
                slowGate.countDown();
            }
        }

        @Override
        public List<Skill> findAll() {
            findAllCalls.incrementAndGet();
            waitIfSlow();
            failIfDown();
            return listed;
        }

        @Override
        public Optional<Skill> findByCode(String code) {
            findByCodeCalls.incrementAndGet();
            waitIfSlow();
            failIfDown();
            return Optional.ofNullable(readableByCode.get(code));
        }

        private void waitIfSlow() {
            CountDownLatch gate = slowGate;
            if (gate != null) {
                slowCallStarted.countDown();
                try {
                    gate.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        private void failIfDown() {
            if (down) {
                throw new SkillCatalogUnavailableException("Référentiel down (test)", null);
            }
        }
    }

    private static final class MutableClock extends Clock {

        private volatile Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}