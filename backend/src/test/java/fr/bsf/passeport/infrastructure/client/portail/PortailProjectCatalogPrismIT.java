package fr.bsf.passeport.infrastructure.client.portail;

import fr.bsf.passeport.domain.model.Project;
import fr.bsf.passeport.domain.model.ProjectStatus;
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
class PortailProjectCatalogPrismIT {

    private static final UUID ALICE = UUID.fromString("0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c");
    private static final UUID CLOSED_PROJECT = UUID.fromString("8f2b6c1d-3a4e-4d5f-9b7a-1c2d3e4f5a6b");

    @Container
    private static final GenericContainer<?> PRISM = new GenericContainer<>("stoplight/prism:5.15.10")
            .withCopyFileToContainer(MountableFile.forHostPath("../docs/contracts/portail"), "/mock")
            .withCommand("mock", "-m", "false", "-h", "0.0.0.0", "/mock/openapi.yaml")
            .withExposedPorts(4010)
            .waitingFor(Wait.forHttp("/api/v1/projects?memberId=" + ALICE)
                    .withHeader("Authorization", "Bearer test")
                    .forStatusCode(200));

    private static PortailProjectCatalog catalog;

    @BeforeAll
    static void createClient() {
        String baseUrl = "http://" + PRISM.getHost() + ":" + PRISM.getMappedPort(4010);
        catalog = new PortailProjectCatalog(RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor(new BearerTokenRelay(ExternalService.PORTAIL))
                .build());
    }

    @BeforeEach
    void signIn() {
        Jwt jwt = Jwt.withTokenValue("test")
                .header("alg", "RS256")
                .subject(ALICE.toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void projectsOfMember_readsTheProjectsOfTheContract() {
        assertThat(catalog.findProjectsOfMember(ALICE))
                .extracting(Project::status)
                .containsExactly(ProjectStatus.EN_COURS, ProjectStatus.TERMINE);
    }

    @Test
    void contentOfAProject_isReadFromTheContract() {
        assertThat(catalog.findProject(CLOSED_PROJECT)).isPresent();
        assertThat(catalog.findTeam(CLOSED_PROJECT)).isNotEmpty();
        assertThat(catalog.findExpectedSkills(CLOSED_PROJECT)).isNotEmpty();
        assertThat(catalog.findValidatedDeliverables(CLOSED_PROJECT))
                .allSatisfy(deliverable -> assertThat(deliverable.contributorIds()).isNotEmpty());
    }
}
