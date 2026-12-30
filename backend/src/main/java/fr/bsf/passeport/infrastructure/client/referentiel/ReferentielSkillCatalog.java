package fr.bsf.passeport.infrastructure.client.referentiel;

import fr.bsf.passeport.domain.model.Skill;
import fr.bsf.passeport.domain.model.SkillStatus;
import fr.bsf.passeport.domain.port.SkillCatalog;
import fr.bsf.passeport.domain.port.SkillCatalogUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/** Errors are read by HTTP status only, never by their text (RFC 9457 format, messages in English that may change). */
public class ReferentielSkillCatalog implements SkillCatalog {

    private static final Logger log = LoggerFactory.getLogger(ReferentielSkillCatalog.class);

    // Maximum accepted by the API, to make as few requests as possible
    static final int PAGE_SIZE = 100;

    // Safety limit, so that a wrong page count from the API never makes an endless loop
    private static final int MAX_PAGES = 50;

    // One new attempt only: the timeout already covers the wake-up of the hosting (up to 60 s),
    // more attempts would only make the user wait longer before the cache is used
    private static final int MAX_ATTEMPTS = 2;

    private final RestClient restClient;

    public ReferentielSkillCatalog(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public List<Skill> findAll() {
        List<Skill> skills = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            int current = page;
            SkillPageResponse response;
            try {
                response = call("list of skills, page " + current, () -> restClient.get()
                        .uri("/api/skills?size={size}&page={page}&sort=code,asc", PAGE_SIZE, current)
                        .retrieve()
                        .body(SkillPageResponse.class));
            } catch (HttpClientErrorException.NotFound e) {
                // Unlike a code, the list always exists: a 404 means a wrong REFERENTIEL_URL or a moved route
                log.error("Référentiel list of skills not found (page {}), check REFERENTIEL_URL: {}", current, e.getMessage());
                throw new SkillCatalogUnavailableException("Référentiel list of skills not found (page " + current + ")", e);
            }

            if (response == null || response.content() == null) {
                throw new SkillCatalogUnavailableException("Empty answer from the Référentiel (page " + current + ")", null);
            }
            for (SkillResponse dto : response.content()) {
                if (hasCode(dto)) {
                    skills.add(toSkill(dto));
                } else {
                    // Without a code a skill cannot be referenced by any goal or proof: dropping it is the
                    // only exception to "never drop a skill", rather than losing the whole list
                    log.warn("Skill without code ignored (page {}, name '{}')", current, dto.name());
                }
            }

            boolean lastPage = response.page() == null || current >= response.page().totalPages() - 1;
            if (lastPage) {
                return List.copyOf(skills);
            }
        }
        log.warn("Référentiel list of skills cut after {} pages ({} skills), the next ones are ignored",
                MAX_PAGES, skills.size());
        return List.copyOf(skills);
    }

    @Override
    public Optional<Skill> findByCode(String code) {
        Objects.requireNonNull(code, "code is required");
        // Locale.ROOT: same upper case whatever the language of the server (in Turkish, "i" would become "İ")
        String upperCaseCode = code.strip().toUpperCase(Locale.ROOT);
        try {
            SkillResponse dto = call("skill " + upperCaseCode, () -> restClient.get()
                    .uri("/api/skills/code/{code}", upperCaseCode)
                    .retrieve()
                    .body(SkillResponse.class));
            return Optional.ofNullable(dto).filter(ReferentielSkillCatalog::hasCode).map(this::toSkill);
        } catch (HttpClientErrorException.NotFound e) {
            log.debug("Skill {} unknown to the Référentiel", upperCaseCode);
            return Optional.empty();
        }
    }

    private <T> T call(String description, Supplier<T> request) {
        for (int attempt = 1; ; attempt++) {
            try {
                return request.get();
            } catch (HttpClientErrorException.NotFound e) {
                // Not a failure: findByCode turns it into an empty result
                throw e;
            } catch (HttpServerErrorException | ResourceAccessException e) {
                // 5xx, timeout or network: the API may be waking up, worth a new attempt
                if (attempt >= MAX_ATTEMPTS) {
                    log.error("Référentiel unavailable ({}) after {} attempts: {}", description, attempt, e.getMessage());
                    throw new SkillCatalogUnavailableException("Référentiel unavailable: " + description, e);
                }
                log.warn("Référentiel did not answer ({}), new attempt: {}", description, e.getMessage());
            } catch (RestClientException e) {
                // Other 4xx or unreadable answer: a new attempt would give the same result
                log.error("Unexpected answer from the Référentiel ({}): {}", description, e.getMessage());
                throw new SkillCatalogUnavailableException("Unexpected answer from the Référentiel: " + description, e);
            }
        }
    }

    private static boolean hasCode(SkillResponse dto) {
        return dto.code() != null && !dto.code().isBlank();
    }

    private Skill toSkill(SkillResponse dto) {
        SkillResponse.CategorySummary category = dto.category();
        return new Skill(
                dto.code(),
                // Never drop a skill: without a name, the code is shown
                dto.name() != null ? dto.name() : dto.code(),
                dto.type(),
                category != null ? category.code() : null,
                category != null ? category.name() : null,
                toStatus(dto.code(), dto.status()));
    }

    private SkillStatus toStatus(String code, String status) {
        if (status != null) {
            try {
                return SkillStatus.valueOf(status);
            } catch (IllegalArgumentException e) {
                // handled below
            }
        }
        // Unknown status: kept as UNKNOWN rather than dropped, so that an acquired skill stays in the passport
        log.warn("Skill {}: status '{}' unknown to the Passeport, kept as UNKNOWN", code, status);
        return SkillStatus.UNKNOWN;
    }
}