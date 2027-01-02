package fr.bsf.passeport.infrastructure.client.auth;

import fr.bsf.passeport.domain.model.ProgramContact;
import fr.bsf.passeport.domain.model.Role;
import fr.bsf.passeport.domain.model.UserProfile;
import fr.bsf.passeport.domain.model.UserSummary;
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
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BsfAuthUserDirectoryTest {

    private static final String BASE_URL = "http://bsf-auth.test";
    private static final UUID ALICE = UUID.fromString("0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c");
    private static final UUID HUGO = UUID.fromString("7c3a8d9b-1e0f-4a2b-9c4d-4e5f6a7b8c9d");
    private static final UUID CLAIRE = UUID.fromString("2d8b3e4c-6f5a-4b7c-8d9e-9f0a1b2c3d4e");
    private static final UUID DAVID = UUID.fromString("3e9c4f5d-7a6b-4c8d-9e0f-0a1b2c3d4e5f");
    private static final UUID FANNY = UUID.fromString("5a1e6b7f-9c8d-4e0f-9a2b-2c3d4e5f6a7b");
    private static final String TOKEN = "claire-access-token";

    private static final String ALICE_JSON = """
            {"id": "0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c", "lastName": "Martin", "firstName": "Alice",
             "email": "alice.martin@exemple.test", "active": true, "programCode": "M2I", "cohort": "2025-2027",
             "entityCode": "DIGITAL"}
            """;

    private static final String HUGO_JSON = """
            {"id": "7c3a8d9b-1e0f-4a2b-9c4d-4e5f6a7b8c9d", "lastName": "Nguyen", "firstName": "Hugo",
             "email": "hugo.nguyen@exemple.test", "active": true, "programCode": "M2I", "cohort": "2025-2027",
             "entityCode": null}
            """;

    private static final String ERROR_JSON = """
            {"timestamp": "2026-12-23T09:00:00Z", "status": %d, "code": "%s", "message": "Message.", "path": "/api"}
            """;

    private static final UserProfile ALICE_PROFILE = new UserProfile(ALICE, "Martin", "Alice",
            "alice.martin@exemple.test", true, "M2I", "2025-2027");

    private MockRestServiceServer server;
    private BsfAuthUserDirectory directory;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestInterceptor(new BearerTokenRelay(ExternalService.BSF_AUTH));
        server = MockRestServiceServer.bindTo(builder).build();
        directory = new BsfAuthUserDirectory(builder.build());
        Jwt jwt = Jwt.withTokenValue(TOKEN).header("alg", "RS256").subject(CLAIRE.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void user_isReadWithTheTokenOfTheSignedInUser_unknownFieldsIgnored() {
        server.expect(requestTo(BASE_URL + "/api/v1/users/" + ALICE)).andExpect(method(GET))
                .andExpect(header("Authorization", "Bearer " + TOKEN))
                .andRespond(withSuccess(ALICE_JSON, MediaType.APPLICATION_JSON));

        assertThat(directory.findUser(ALICE)).contains(ALICE_PROFILE);
        server.verify();
    }

    @Test
    void user_returnsEmpty_whenBsfAuthDoesNotKnowIt() {
        server.expect(requestTo(BASE_URL + "/api/v1/users/" + ALICE))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body(ERROR_JSON.formatted(404, "RESSOURCE_INTROUVABLE")));

        assertThat(directory.findUser(ALICE)).isEmpty();
    }

    @Test
    void activeTutor_isReadForAnApprentice() {
        server.expect(requestTo(BASE_URL + "/api/v1/users/" + ALICE + "/tutor")).andRespond(withSuccess("""
                {"id": "2d8b3e4c-6f5a-4b7c-8d9e-9f0a1b2c3d4e", "lastName": "Durand", "firstName": "Claire",
                 "email": "claire.durand@exemple.test"}
                """, MediaType.APPLICATION_JSON));

        assertThat(directory.findActiveTutor(ALICE))
                .contains(new UserSummary(CLAIRE, "Durand", "Claire", "claire.durand@exemple.test"));
    }

    @Test
    void activeTutor_isEmpty_whenBsfAuthAnswersNoContent() {
        server.expect(requestTo(BASE_URL + "/api/v1/users/" + ALICE + "/tutor")).andRespond(withNoContent());

        assertThat(directory.findActiveTutor(ALICE)).isEmpty();
    }

    @Test
    void apprenticesOfTutor_areReadFromTheCurrentTutorships() {
        server.expect(requestTo(BASE_URL + "/api/v1/users/" + CLAIRE + "/apprentices")).andRespond(withSuccess("""
                [{"tutorId": "2d8b3e4c-6f5a-4b7c-8d9e-9f0a1b2c3d4e",
                  "apprentice": {"id": "0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c", "lastName": "Martin",
                                 "firstName": "Alice", "email": "alice.martin@exemple.test"},
                  "startAt": "2026-09-01T08:00:00Z", "endAt": null}]
                """, MediaType.APPLICATION_JSON));

        assertThat(directory.findApprenticesOfTutor(CLAIRE))
                .containsExactly(new UserSummary(ALICE, "Martin", "Alice", "alice.martin@exemple.test"));
    }

    @Test
    void apprenticesOfProgram_readsEveryPage() {
        String url = BASE_URL + "/api/v1/users?role=ALTERNANT&programCode=M2I&page=%d&size=100";
        server.expect(requestTo(url.formatted(0))).andRespond(withSuccess(page(ALICE_JSON, 0, 2),
                MediaType.APPLICATION_JSON));
        server.expect(requestTo(url.formatted(1))).andRespond(withSuccess(page(HUGO_JSON, 1, 2),
                MediaType.APPLICATION_JSON));

        assertThat(directory.findApprenticesOfProgram("M2I")).extracting(UserProfile::id).containsExactly(ALICE, HUGO);
        server.verify();
    }

    @Test
    void programContacts_keepTheirRoles_andIgnoreRolesUnknownToThePasseport() {
        server.expect(requestTo(BASE_URL + "/api/v1/programs/M2I/referents")).andRespond(withSuccess("""
                [{"id": "3e9c4f5d-7a6b-4c8d-9e0f-0a1b2c3d4e5f", "lastName": "Leroy", "firstName": "David",
                  "email": "david.leroy@exemple.test", "roles": ["REFERENT_M2I"]},
                 {"id": "5a1e6b7f-9c8d-4e0f-9a2b-2c3d4e5f6a7b", "lastName": "Moreau", "firstName": "Fanny",
                  "email": "fanny.moreau@exemple.test", "roles": ["RESPONSABLE_PEDAGOGIQUE", "NOUVEAU_ROLE"]}]
                """, MediaType.APPLICATION_JSON));

        assertThat(directory.findProgramContacts("M2I")).containsExactly(
                new ProgramContact(DAVID, "Leroy", "David", "david.leroy@exemple.test", Set.of(Role.REFERENT_M2I)),
                new ProgramContact(FANNY, "Moreau", "Fanny", "fanny.moreau@exemple.test",
                        Set.of(Role.RESPONSABLE_PEDAGOGIQUE)));
    }

    @Test
    void refusedToken_becomesAnAuthenticationError() {
        server.expect(requestTo(BASE_URL + "/api/v1/users/" + ALICE + "/tutor"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                        .body(ERROR_JSON.formatted(401, "NON_AUTHENTIFIE")));

        assertThatThrownBy(() -> directory.findActiveTutor(ALICE)).isInstanceOf(ExternalAuthenticationException.class);
    }

    @Test
    void forbiddenRead_becomesAnAccessDeniedError() {
        server.expect(requestTo(BASE_URL + "/api/v1/programs/MAALSI/referents"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                        .body(ERROR_JSON.formatted(403, "ACCES_REFUSE")));

        assertThatThrownBy(() -> directory.findProgramContacts("MAALSI"))
                .isInstanceOf(ExternalAccessDeniedException.class);
    }

    @Test
    void unknownTutor_becomesANotFoundError() {
        server.expect(requestTo(BASE_URL + "/api/v1/users/" + CLAIRE + "/apprentices"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body(ERROR_JSON.formatted(404, "RESSOURCE_INTROUVABLE")));

        assertThatThrownBy(() -> directory.findApprenticesOfTutor(CLAIRE))
                .isInstanceOf(ExternalResourceNotFoundException.class);
    }

    @Test
    void serverErrorOrTimeout_becomesAnUnavailableError() {
        server.expect(requestTo(BASE_URL + "/api/v1/users/" + ALICE)).andRespond(withServerError());
        server.expect(requestTo(BASE_URL + "/api/v1/users/" + HUGO))
                .andRespond(withException(new SocketTimeoutException("read timed out")));

        assertThatThrownBy(() -> directory.findUser(ALICE)).isInstanceOf(ExternalServiceUnavailableException.class)
                .extracting(e -> ((ExternalServiceUnavailableException) e).service())
                .isEqualTo(ExternalService.BSF_AUTH);
        assertThatThrownBy(() -> directory.findUser(HUGO)).isInstanceOf(ExternalServiceUnavailableException.class);
    }

    private static String page(String user, int page, int totalPages) {
        return """
                {"content": [%s], "page": %d, "size": 100, "totalElements": %d, "totalPages": %d}
                """.formatted(user, page, totalPages, totalPages);
    }
}
