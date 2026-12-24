package fr.bsf.passeport.infrastructure.client.referentiel;

import fr.bsf.passeport.domain.model.Skill;
import fr.bsf.passeport.domain.model.SkillStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Skipped rather than failed without Docker, so that mvn verify still works on a machine without it
@Testcontainers(disabledWithoutDocker = true)
class ReferentielSkillCatalogPrismIT {

    // Same image and options as the referentiel-mock service of docker-compose.yml (-m false: Prism 5.15 bug)
    @Container
    private static final GenericContainer<?> PRISM = new GenericContainer<>("stoplight/prism:5.15.10")
            .withCopyFileToContainer(MountableFile.forHostPath("../docs/contracts/referentiel"), "/mock")
            .withCommand("mock", "-m", "false", "-h", "0.0.0.0", "/mock/mock.yaml")
            .withExposedPorts(4010)
            .waitingFor(Wait.forHttp("/actuator/health").forStatusCode(200));

    private static ReferentielSkillCatalog catalog;

    @BeforeAll
    static void createClient() {
        String baseUrl = "http://" + PRISM.getHost() + ":" + PRISM.getMappedPort(4010);
        catalog = new ReferentielSkillCatalog(RestClient.builder().baseUrl(baseUrl).build());
    }

    @Test
    void findByCode_readsAnActiveSkill() {
        assertThat(catalog.findByCode("JAVA")).contains(new Skill("JAVA", "Java", "HARD_SKILL",
                "DEV_BACKEND", "Développement backend", SkillStatus.ACTIVE));
    }

    @Test
    void findByCode_readsTheDeprecatedSkillOfTheMock() {
        assertThat(catalog.findByCode("jquery")).map(Skill::status).contains(SkillStatus.DEPRECATED);
    }

    @Test
    void findByCode_returnsEmpty_whenTheCodeIsUnknown() {
        assertThat(catalog.findByCode("INCONNU")).isEmpty();
    }

    @Test
    void findAll_readsTheWholeMock() {
        List<Skill> skills = catalog.findAll();

        assertThat(skills).hasSize(11);
        assertThat(skills).extracting(Skill::code).contains("JAVA", "SPRING_BOOT", "TRAVAIL_EQUIPE", "JQUERY");
    }
}