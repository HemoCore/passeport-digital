package fr.bsf.passeport.infrastructure.client.auth;

import fr.bsf.passeport.domain.model.Role;
import fr.bsf.passeport.domain.model.UserProfile;
import fr.bsf.passeport.domain.model.UserSummary;
import fr.bsf.passeport.domain.port.ExternalService;
import fr.bsf.passeport.infrastructure.client.BearerTokenRelay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
class BsfAuthUserDirectoryPrismIT {

    private static final UUID ALICE = UUID.fromString("0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c");
    private static final UUID CLAIRE = UUID.fromString("2d8b3e4c-6f5a-4b7c-8d9e-9f0a1b2c3d4e");

    @Container
    private static final GenericContainer<?> PRISM = new GenericContainer<>("stoplight/prism:5.15.10")
            .withCopyFileToContainer(MountableFile.forHostPath("../docs/contracts/auth"), "/mock")
            .withCommand("mock", "-m", "false", "-h", "0.0.0.0", "/mock/openapi.yaml")
            .withExposedPorts(4010)
            .waitingFor(Wait.forHttp("/.well-known/jwks.json").forStatusCode(200));

    private static BsfAuthUserDirectory directory;

    @BeforeAll
    static void createClient() {
        String baseUrl = "http://" + PRISM.getHost() + ":" + PRISM.getMappedPort(4010);
        directory = new BsfAuthUserDirectory(RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor(new BearerTokenRelay(ExternalService.BSF_AUTH))
                .build());
    }

    @BeforeEach
    void signIn() {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "RS256").subject(CLAIRE.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void profileAndTutor_areReadFromTheContract() {
        assertThat(directory.findUser(ALICE)).map(UserProfile::programCode).contains("M2I");
        assertThat(directory.findActiveTutor(ALICE)).map(UserSummary::id).contains(CLAIRE);
    }

    @Test
    void apprenticesAndReferents_areReadFromTheContract() {
        assertThat(directory.findApprenticesOfTutor(CLAIRE)).extracting(UserSummary::id).contains(ALICE);
        assertThat(directory.findApprenticesOfProgram("M2I")).extracting(UserProfile::id).contains(ALICE);
        assertThat(directory.findProgramContacts("M2I"))
                .anySatisfy(contact -> assertThat(contact.roles()).contains(Role.RESPONSABLE_PEDAGOGIQUE));
    }
}
