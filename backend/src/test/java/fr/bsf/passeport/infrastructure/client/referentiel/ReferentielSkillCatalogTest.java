package fr.bsf.passeport.infrastructure.client.referentiel;

import fr.bsf.passeport.domain.model.Skill;
import fr.bsf.passeport.domain.model.SkillStatus;
import fr.bsf.passeport.domain.port.SkillCatalogUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.twice;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.GET;

/** Fake HTTP server (MockRestServiceServer): no network and no Spring context, so the tests run in milliseconds. */
class ReferentielSkillCatalogTest {

    private static final String BASE_URL = "http://referentiel.test";
    private static final String LIST_URL = BASE_URL + "/api/skills?size=100&page=%d&sort=code,asc";

    private static final String JAVA = """
            {"id": 21, "code": "JAVA", "name": "Java", "description": "Langage orienté objet.",
             "type": "HARD_SKILL", "status": "ACTIVE",
             "category": {"id": 9, "code": "DEV_BACKEND", "name": "Développement backend"},
             "aliases": ["Java SE"], "tags": ["backend"],
             "levels": [{"level": 1, "label": "Non maîtrisé", "description": "Aucune pratique."}],
             "createdAt": "2026-11-27T12:16:55.173565Z", "updatedAt": "2026-11-27T12:16:55.173565Z"}
            """;

    private static final String JQUERY = """
            {"id": 99, "code": "JQUERY", "name": "jQuery", "type": "HARD_SKILL", "status": "DEPRECATED",
             "category": {"id": 8, "code": "DEV_FRONTEND", "name": "Développement frontend"}}
            """;

    private static final String PROBLEM_404 = """
            {"type": "about:blank", "title": "Not Found", "status": 404,
             "detail": "Skill with code INCONNU not found", "instance": "/api/skills/code/INCONNU"}
            """;

    private MockRestServiceServer server;
    private ReferentielSkillCatalog catalog;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        catalog = new ReferentielSkillCatalog(builder.build());
    }

    @Test
    void findByCode_readsAnActiveSkill_withOnlyTheUsedFields() {
        server.expect(once(), requestTo(BASE_URL + "/api/skills/code/JAVA")).andExpect(method(GET))
                .andRespond(withSuccess(JAVA, MediaType.APPLICATION_JSON));

        Optional<Skill> skill = catalog.findByCode("JAVA");

        assertThat(skill).contains(new Skill("JAVA", "Java", "HARD_SKILL", "DEV_BACKEND",
                "Développement backend", SkillStatus.ACTIVE));
        server.verify();
    }

    @Test
    void findByCode_readsADeprecatedSkill() {
        server.expect(requestTo(BASE_URL + "/api/skills/code/JQUERY"))
                .andRespond(withSuccess(JQUERY, MediaType.APPLICATION_JSON));

        Optional<Skill> skill = catalog.findByCode("JQUERY");

        assertThat(skill).map(Skill::status).contains(SkillStatus.DEPRECATED);
    }

    @Test
    void findByCode_putsTheCodeInUpperCase() {
        server.expect(requestTo(BASE_URL + "/api/skills/code/JAVA"))
                .andRespond(withSuccess(JAVA, MediaType.APPLICATION_JSON));

        Optional<Skill> skill = catalog.findByCode(" java ");

        assertThat(skill).map(Skill::code).contains("JAVA");
        server.verify();
    }

    @Test
    void findByCode_returnsEmpty_whenTheCodeIsUnknown() {
        server.expect(once(), requestTo(BASE_URL + "/api/skills/code/INCONNU"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_PROBLEM_JSON).body(PROBLEM_404));

        assertThat(catalog.findByCode("INCONNU")).isEmpty();
        server.verify();
    }

    @Test
    void findByCode_keepsASkillWithAnUnknownStatus_asUnknown() {
        server.expect(requestTo(BASE_URL + "/api/skills/code/JAVA"))
                .andRespond(withSuccess(JAVA.replace("\"ACTIVE\"", "\"ARCHIVED\""), MediaType.APPLICATION_JSON));

        Optional<Skill> skill = catalog.findByCode("JAVA");

        assertThat(skill).map(Skill::status).contains(SkillStatus.UNKNOWN);
        assertThat(skill).map(Skill::name).contains("Java");
    }

    @Test
    void findByCode_succeeds_whenTheSecondAttemptAnswers() {
        server.expect(requestTo(BASE_URL + "/api/skills/code/JAVA")).andRespond(withServerError());
        server.expect(requestTo(BASE_URL + "/api/skills/code/JAVA"))
                .andRespond(withSuccess(JAVA, MediaType.APPLICATION_JSON));

        assertThat(catalog.findByCode("JAVA")).isPresent();
        server.verify();
    }

    @Test
    void findByCode_retriesOnceAfterATimeout() {
        server.expect(requestTo(BASE_URL + "/api/skills/code/JAVA"))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));
        server.expect(requestTo(BASE_URL + "/api/skills/code/JAVA"))
                .andRespond(withSuccess(JAVA, MediaType.APPLICATION_JSON));

        assertThat(catalog.findByCode("JAVA")).isPresent();
        server.verify();
    }

    @Test
    void findByCode_throwsUnavailable_afterTwoServerErrors() {
        server.expect(twice(), requestTo(BASE_URL + "/api/skills/code/JAVA")).andRespond(withServerError());

        assertThatThrownBy(() -> catalog.findByCode("JAVA"))
                .isInstanceOf(SkillCatalogUnavailableException.class);
        server.verify();
    }

    @Test
    void findByCode_doesNotRetry_onABadRequest() {
        server.expect(once(), requestTo(BASE_URL + "/api/skills/code/JAVA"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> catalog.findByCode("JAVA"))
                .isInstanceOf(SkillCatalogUnavailableException.class);
        server.verify();
    }

    @Test
    void findAll_readsEveryPage() {
        server.expect(requestTo(LIST_URL.formatted(0))).andRespond(withSuccess("""
                {"content": [%s], "page": {"size": 100, "number": 0, "totalElements": 2, "totalPages": 2}}
                """.formatted(JAVA), MediaType.APPLICATION_JSON));
        server.expect(requestTo(LIST_URL.formatted(1))).andRespond(withSuccess("""
                {"content": [%s], "page": {"size": 100, "number": 1, "totalElements": 2, "totalPages": 2}}
                """.formatted(JQUERY), MediaType.APPLICATION_JSON));

        List<Skill> skills = catalog.findAll();

        assertThat(skills).extracting(Skill::code).containsExactly("JAVA", "JQUERY");
        server.verify();
    }

    @Test
    void findAll_throwsUnavailable_afterTwoServerErrors() {
        server.expect(twice(), requestTo(LIST_URL.formatted(0))).andRespond(withServerError());

        assertThatThrownBy(() -> catalog.findAll()).isInstanceOf(SkillCatalogUnavailableException.class);
        server.verify();
    }

    @Test
    void findAll_throwsUnavailable_whenTheListIsNotFound() {
        server.expect(once(), requestTo(LIST_URL.formatted(0)))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> catalog.findAll()).isInstanceOf(SkillCatalogUnavailableException.class);
        server.verify();
    }

    @Test
    void findAll_ignoresASkillWithoutCode_andKeepsTheOthers() {
        String withoutCode = """
                {"id": 50, "code": null, "name": "Kotlin", "type": "HARD_SKILL", "status": "ACTIVE"}
                """;
        server.expect(requestTo(LIST_URL.formatted(0))).andRespond(withSuccess("""
                {"content": [%s, %s], "page": {"size": 100, "number": 0, "totalElements": 2, "totalPages": 1}}
                """.formatted(JAVA, withoutCode), MediaType.APPLICATION_JSON));

        assertThat(catalog.findAll()).extracting(Skill::code).containsExactly("JAVA");
    }
}