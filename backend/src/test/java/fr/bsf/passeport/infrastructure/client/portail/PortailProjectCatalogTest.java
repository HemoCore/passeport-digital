package fr.bsf.passeport.infrastructure.client.portail;

import fr.bsf.passeport.domain.model.Deliverable;
import fr.bsf.passeport.domain.model.ExpectedSkill;
import fr.bsf.passeport.domain.model.Project;
import fr.bsf.passeport.domain.model.ProjectStatus;
import fr.bsf.passeport.domain.model.TeamMember;
import fr.bsf.passeport.domain.port.ExternalAccessDeniedException;
import fr.bsf.passeport.domain.port.ExternalAuthenticationException;
import fr.bsf.passeport.domain.port.ExternalResourceNotFoundException;
import fr.bsf.passeport.domain.port.ExternalService;
import fr.bsf.passeport.domain.port.ExternalServiceUnavailableException;
import fr.bsf.passeport.infrastructure.client.BearerTokenRelay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PortailProjectCatalogTest {

    private static final String BASE_URL = "http://portail.test";
    private static final UUID ALICE = UUID.fromString("0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c");
    private static final UUID HUGO = UUID.fromString("7c3a8d9b-1e0f-4a2b-9c4d-4e5f6a7b8c9d");
    private static final UUID CLOSED_PROJECT = UUID.fromString("8f2b6c1d-3a4e-4d5f-9b7a-1c2d3e4f5a6b");
    private static final UUID OPEN_PROJECT = UUID.fromString("a4d7e9f0-5b6c-4e8d-8a1b-2f3e4d5c6b7a");
    private static final String PROJECT_URL = BASE_URL + "/api/v1/projects/" + CLOSED_PROJECT;
    private static final String TOKEN = "alice-access-token";

    private static final String OPEN_PROJECT_JSON = """
            {"id": "a4d7e9f0-5b6c-4e8d-8a1b-2f3e4d5c6b7a", "title": "Réservation des salles de révision",
             "problem": "Les salles libres ne sont pas connues.", "objectives": "Livrer une application web.",
             "programCode": "M2I", "status": "EN_COURS", "startDate": "2026-11-03", "sponsor": "champ futur"}
            """;

    private static final String CLOSED_PROJECT_JSON = """
            {"id": "8f2b6c1d-3a4e-4d5f-9b7a-1c2d3e4f5a6b", "title": "Suivi des prêts de matériel",
             "problem": "Les prêts sont notés sur papier.", "objectives": "Livrer une API.",
             "programCode": "M2I", "status": "TERMINE", "startDate": "2026-09-08", "endDate": "2026-11-20",
             "confidential": true}
            """;

    private static final String ERROR_JSON = """
            {"timestamp": "2026-12-23T09:00:00Z", "status": %d, "code": "%s", "message": "Message.", "path": "/api"}
            """;

    private MockRestServiceServer server;
    private PortailProjectCatalog catalog;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestInterceptor(new BearerTokenRelay(ExternalService.PORTAIL));
        server = MockRestServiceServer.bindTo(builder).build();
        catalog = new PortailProjectCatalog(builder.build());
        signIn();
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void projectsOfMember_readsEveryPage_withTheTokenOfTheSignedInUser_closedProjectsIncluded() {
        server.expect(requestTo(BASE_URL + "/api/v1/projects?memberId=" + ALICE + "&page=0&size=100"))
                .andExpect(method(GET))
                .andExpect(header("Authorization", "Bearer " + TOKEN))
                .andRespond(withSuccess(page(OPEN_PROJECT_JSON, 0, 2), MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/api/v1/projects?memberId=" + ALICE + "&page=1&size=100"))
                .andExpect(header("Authorization", "Bearer " + TOKEN))
                .andRespond(withSuccess(page(CLOSED_PROJECT_JSON, 1, 2), MediaType.APPLICATION_JSON));

        List<Project> projects = catalog.findProjectsOfMember(ALICE);

        assertThat(projects).containsExactly(
                new Project(OPEN_PROJECT, "Réservation des salles de révision", "Les salles libres ne sont pas connues.",
                        "Livrer une application web.", "M2I", ProjectStatus.EN_COURS, LocalDate.of(2026, 11, 3),
                        null, false),
                new Project(CLOSED_PROJECT, "Suivi des prêts de matériel", "Les prêts sont notés sur papier.",
                        "Livrer une API.", "M2I", ProjectStatus.TERMINE, LocalDate.of(2026, 9, 8),
                        LocalDate.of(2026, 11, 20), true));
        server.verify();
    }

    @Test
    void projectsOfMember_returnsAnEmptyList_whenTheApprenticeHasNoProject() {
        server.expect(requestTo(BASE_URL + "/api/v1/projects?memberId=" + ALICE + "&page=0&size=100"))
                .andRespond(withSuccess("""
                        {"content": [], "page": 0, "size": 100, "totalElements": 0, "totalPages": 0}
                        """, MediaType.APPLICATION_JSON));

        assertThat(catalog.findProjectsOfMember(ALICE)).isEmpty();
    }

    @Test
    void project_withAStatusUnknownToThePasseport_isKeptAsUnknown() {
        server.expect(requestTo(PROJECT_URL)).andRespond(withSuccess(
                CLOSED_PROJECT_JSON.replace("TERMINE", "SUSPENDU"), MediaType.APPLICATION_JSON));

        assertThat(catalog.findProject(CLOSED_PROJECT)).map(Project::status).contains(ProjectStatus.UNKNOWN);
    }

    @Test
    void project_returnsEmpty_whenThePortailDoesNotKnowIt() {
        server.expect(requestTo(PROJECT_URL))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body(ERROR_JSON.formatted(404, "RESSOURCE_INTROUVABLE")));

        assertThat(catalog.findProject(CLOSED_PROJECT)).isEmpty();
    }

    @Test
    void team_keepsTheWholeHistory_includingMembersWhoLeft() {
        server.expect(requestTo(PROJECT_URL + "/team")).andRespond(withSuccess("""
                [{"userId": "0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c", "projectRole": "Développeuse back-end",
                  "assignedAt": "2026-09-07T08:00:00Z", "removedAt": "2026-11-20T16:00:00Z"},
                 {"userId": "7c3a8d9b-1e0f-4a2b-9c4d-4e5f6a7b8c9d", "projectRole": "Base de données",
                  "assignedAt": "2026-09-07T08:05:00Z", "removedAt": null}]
                """, MediaType.APPLICATION_JSON));

        assertThat(catalog.findTeam(CLOSED_PROJECT)).containsExactly(
                new TeamMember(ALICE, "Développeuse back-end", Instant.parse("2026-09-07T08:00:00Z"),
                        Instant.parse("2026-11-20T16:00:00Z")),
                new TeamMember(HUGO, "Base de données", Instant.parse("2026-09-07T08:05:00Z"), null));
    }

    @Test
    void expectedSkills_areReadByCode_withAnOptionalExpectedProof() {
        server.expect(requestTo(PROJECT_URL + "/expected-skills")).andRespond(withSuccess("""
                [{"skillCode": "JAVA", "proofDetails": null},
                 {"skillCode": "SPRING_BOOT", "proofDetails": "Une route de l'API avec ses tests."}]
                """, MediaType.APPLICATION_JSON));

        assertThat(catalog.findExpectedSkills(CLOSED_PROJECT)).containsExactly(
                new ExpectedSkill("JAVA", null),
                new ExpectedSkill("SPRING_BOOT", "Une route de l'API avec ses tests."));
    }

    @Test
    void validatedDeliverables_canBeClaimedOnlyByTheirContributors() {
        server.expect(requestTo(PROJECT_URL + "/deliverables?status=VALIDE")).andRespond(withSuccess("""
                [{"id": "d6f9a2b3-7c8e-4a0f-9d4b-5c6e7f8a9b0c", "projectId": "8f2b6c1d-3a4e-4d5f-9b7a-1c2d3e4f5a6b",
                  "title": "API de gestion des prêts", "url": "https://git.exemple.test/prets-materiel/api",
                  "status": "VALIDE", "validatedAt": "2026-11-13T10:00:00Z", "versionNumber": 2,
                  "contributors": [{"userId": "0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c"}]}]
                """, MediaType.APPLICATION_JSON));

        List<Deliverable> deliverables = catalog.findValidatedDeliverables(CLOSED_PROJECT);

        assertThat(deliverables).singleElement().satisfies(deliverable -> {
            assertThat(deliverable.title()).isEqualTo("API de gestion des prêts");
            assertThat(deliverable.versionNumber()).isEqualTo(2);
            assertThat(deliverable.canBeClaimedBy(ALICE)).isTrue();
            assertThat(deliverable.canBeClaimedBy(HUGO)).isFalse();
        });
    }

    @Test
    void refusedToken_becomesAnAuthenticationError() {
        server.expect(requestTo(PROJECT_URL + "/team"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                        .body(ERROR_JSON.formatted(401, "NON_AUTHENTIFIE")));

        assertThatThrownBy(() -> catalog.findTeam(CLOSED_PROJECT))
                .isInstanceOf(ExternalAuthenticationException.class);
    }

    @Test
    void forbiddenProject_becomesAnAccessDeniedError() {
        server.expect(requestTo(PROJECT_URL + "/team"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                        .body(ERROR_JSON.formatted(403, "ACCES_REFUSE")));

        assertThatThrownBy(() -> catalog.findTeam(CLOSED_PROJECT))
                .isInstanceOf(ExternalAccessDeniedException.class);
    }

    @Test
    void unknownProject_whenReadingItsContent_becomesANotFoundError() {
        server.expect(requestTo(PROJECT_URL + "/expected-skills"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body(ERROR_JSON.formatted(404, "RESSOURCE_INTROUVABLE")));

        assertThatThrownBy(() -> catalog.findExpectedSkills(CLOSED_PROJECT))
                .isInstanceOf(ExternalResourceNotFoundException.class);
    }

    @Test
    void serverError_becomesAnUnavailableError() {
        server.expect(requestTo(PROJECT_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> catalog.findProject(CLOSED_PROJECT))
                .isInstanceOf(ExternalServiceUnavailableException.class)
                .extracting(e -> ((ExternalServiceUnavailableException) e).service())
                .isEqualTo(ExternalService.PORTAIL);
    }

    @Test
    void timeout_becomesAnUnavailableError() {
        server.expect(requestTo(PROJECT_URL)).andRespond(withException(new SocketTimeoutException("read timed out")));

        assertThatThrownBy(() -> catalog.findProject(CLOSED_PROJECT))
                .isInstanceOf(ExternalServiceUnavailableException.class);
    }

    @Test
    void withoutSignedInUser_thePortailIsNeverCalled() {
        SecurityContextHolder.clearContext();
        server.expect(never(), requestTo(PROJECT_URL));

        assertThatThrownBy(() -> catalog.findProject(CLOSED_PROJECT))
                .isInstanceOf(ExternalAuthenticationException.class);
        server.verify();
    }

    private static String page(String project, int page, int totalPages) {
        return """
                {"content": [%s], "page": %d, "size": 100, "totalElements": %d, "totalPages": %d}
                """.formatted(project, page, totalPages, totalPages);
    }

    private static void signIn() {
        Jwt jwt = Jwt.withTokenValue(TOKEN)
                .header("alg", "RS256")
                .subject(ALICE.toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }
}
