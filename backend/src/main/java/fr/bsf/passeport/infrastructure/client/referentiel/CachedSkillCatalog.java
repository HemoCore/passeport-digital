package fr.bsf.passeport.infrastructure.client.referentiel;

import fr.bsf.passeport.domain.model.Skill;
import fr.bsf.passeport.domain.port.SkillCatalog;
import fr.bsf.passeport.domain.port.SkillCatalogUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

/** Keeps the whole Référentiel in memory: once the cache is filled, users never wait for the API. */
public class CachedSkillCatalog implements SkillCatalog {

    private static final Logger log = LoggerFactory.getLogger(CachedSkillCatalog.class);

    // After a failure, no call for 1 minute: otherwise every request would wait again up to 2 minutes
    // (60 s timeout and one new attempt) while the API is down
    static final Duration RETRY_DELAY = Duration.ofMinutes(1);

    private final SkillCatalog referentiel;
    private final Duration ttl;
    private final Clock clock;
    private final Executor executor;

    private final Object loadLock = new Object();
    private final AtomicBoolean reloading = new AtomicBoolean(false);
    private volatile Snapshot snapshot;
    private volatile Instant noCallBefore = Instant.MIN;

    public CachedSkillCatalog(SkillCatalog referentiel, Duration ttl, Clock clock, Executor executor) {
        this.referentiel = referentiel;
        this.ttl = ttl;
        this.clock = clock;
        this.executor = executor;
    }

    @Override
    public List<Skill> findAll() {
        return currentSnapshot().skills().values().stream()
                .sorted(Comparator.comparing(Skill::code))
                .toList();
    }

    @Override
    public Optional<Skill> findByCode(String code) {
        Objects.requireNonNull(code, "code is required");
        String upperCaseCode = code.strip().toUpperCase(Locale.ROOT);
        Snapshot current = currentSnapshot();

        Skill cached = current.skills().get(upperCaseCode);
        if (cached != null) {
            return Optional.of(cached);
        }

        if (current.unknownCodes().contains(upperCaseCode)) {
            return Optional.empty();
        }

        // Absent from the cache (added since the last load, or unknown): read on its own, then kept
        checkRetryDelay();
        try {
            Optional<Skill> skill = referentiel.findByCode(upperCaseCode);
            if (skill.isPresent()) {
                current.skills().put(skill.get().code(), skill.get());
            } else {
                // Kept until the next reload only, so that a skill added later to the Référentiel shows up
                current.unknownCodes().add(upperCaseCode);
            }
            return skill;
        } catch (SkillCatalogUnavailableException e) {
            recordFailure();
            throw e;
        }
    }

    /** Fills the cache in the background at startup, which also wakes the API up. */
    public void warmUp() {
        executor.execute(() -> {
            try {
                currentSnapshot();
            } catch (SkillCatalogUnavailableException e) {
                log.warn("Référentiel not loaded at startup, next try on the first request: {}", e.getMessage());
            }
        });
    }

    private Snapshot currentSnapshot() {
        Snapshot current = snapshot;
        if (current == null) {
            return loadNow();
        }
        if (!clock.instant().isBefore(current.loadedAt().plus(ttl))) {
            reloadInBackground();
        }
        // Stale or not, the cache is served at once
        return current;
    }

    // Empty cache: nothing to show, so this is the only case where the caller waits for the API
    private Snapshot loadNow() {
        synchronized (loadLock) {
            if (snapshot != null) {
                return snapshot;
            }
            checkRetryDelay();
            snapshot = load();
            return snapshot;
        }
    }

    // One reload at a time; the others keep serving the stale cache
    private void reloadInBackground() {
        if (clock.instant().isBefore(noCallBefore) || !reloading.compareAndSet(false, true)) {
            return;
        }
        try {
            executor.execute(() -> {
                try {
                    snapshot = load();
                } catch (RuntimeException e) {
                    log.warn("Référentiel reload failed, stale cache still served: {}", e.getMessage());
                } finally {
                    reloading.set(false);
                }
            });
        } catch (RejectedExecutionException e) {
            reloading.set(false);
            log.warn("Référentiel reload not started: {}", e.getMessage());
        }
    }

    private Snapshot load() {
        try {
            Map<String, Skill> skills = new ConcurrentHashMap<>();
            referentiel.findAll().forEach(skill -> skills.put(skill.code(), skill));
            log.info("Référentiel loaded: {} skills", skills.size());
            return new Snapshot(skills, ConcurrentHashMap.newKeySet(), clock.instant());
        } catch (SkillCatalogUnavailableException e) {
            recordFailure();
            throw e;
        }
    }

    private void checkRetryDelay() {
        if (clock.instant().isBefore(noCallBefore)) {
            throw new SkillCatalogUnavailableException(
                    "Référentiel failed less than " + RETRY_DELAY.toMinutes() + " minute ago, not called again yet", null);
        }
    }

    private void recordFailure() {
        noCallBefore = clock.instant().plus(RETRY_DELAY);
    }

    private record Snapshot(Map<String, Skill> skills, Set<String> unknownCodes, Instant loadedAt) {
    }
}