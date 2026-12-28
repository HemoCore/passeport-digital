package fr.bsf.passeport.application.service;

import fr.bsf.passeport.domain.model.Skill;
import fr.bsf.passeport.domain.model.SkillLabel;
import fr.bsf.passeport.domain.model.SkillStatus;
import fr.bsf.passeport.domain.port.SkillCatalog;
import fr.bsf.passeport.domain.port.SkillCatalogUnavailableException;
import fr.bsf.passeport.presentation.dto.SkillDto;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SkillLabelResolverTest {

    private static final Skill JAVA = skill("JAVA", "Java", SkillStatus.ACTIVE);
    private static final Skill JQUERY = skill("JQUERY", "jQuery", SkillStatus.DEPRECATED);
    private static final Skill NEW_SKILL = skill("NEW_SKILL", "Nouvelle compétence", SkillStatus.UNKNOWN);

    private final FakeCatalog catalog = new FakeCatalog(Map.of(
            "JAVA", JAVA, "JQUERY", JQUERY, "NEW_SKILL", NEW_SKILL));
    private final SkillLabelResolver resolver = new SkillLabelResolver(catalog);

    @Test
    void activeSkill_isShownWithItsName_notArchived() {
        assertThat(resolver.resolve("JAVA")).isEqualTo(new SkillLabel("JAVA", "Java", false));
    }

    @Test
    void deprecatedSkill_isShownWithItsName_archived() {
        assertThat(resolver.resolve("JQUERY")).isEqualTo(new SkillLabel("JQUERY", "jQuery", true));
    }

    @Test
    void unknownCode_isShownByItsCodeAlone() {
        assertThat(resolver.resolve("inconnu")).isEqualTo(new SkillLabel("INCONNU", "INCONNU", false));
    }

    @Test
    void unavailableReferentiel_showsTheCodeAlone_withoutFailing() {
        catalog.down = true;

        assertThat(resolver.resolve("JAVA")).isEqualTo(new SkillLabel("JAVA", "JAVA", false));
    }

    @Test
    void unexpectedError_showsTheCodeAlone_withoutFailing() {
        catalog.unexpectedError = new IllegalStateException("bug (test)");

        assertThat(resolver.resolve("JAVA")).isEqualTo(new SkillLabel("JAVA", "JAVA", false));
    }

    @Test
    void unknownStatus_isNotShownAsArchived() {
        assertThat(resolver.resolve("NEW_SKILL").archived()).isFalse();
    }

    @Test
    void resolveAll_mixesTheCases_inTheGivenOrder_withoutDuplicates() {
        Map<String, SkillLabel> labels = resolver.resolveAll(List.of("JQUERY", "java", "INCONNU", "JAVA"));

        assertThat(labels).containsExactly(
                Map.entry("JQUERY", new SkillLabel("JQUERY", "jQuery", true)),
                Map.entry("JAVA", new SkillLabel("JAVA", "Java", false)),
                Map.entry("INCONNU", new SkillLabel("INCONNU", "INCONNU", false)));
    }

    @Test
    void skillDto_carriesTheArchivedIndicatorToTheFront() {
        assertThat(SkillDto.from(resolver.resolve("JQUERY"))).isEqualTo(new SkillDto("JQUERY", "jQuery", true));
    }

    private static Skill skill(String code, String name, SkillStatus status) {
        return new Skill(code, name, "HARD_SKILL", "INFORMATIQUE", "Informatique", status);
    }

    private static final class FakeCatalog implements SkillCatalog {

        private final Map<String, Skill> skills;
        boolean down;
        RuntimeException unexpectedError;

        FakeCatalog(Map<String, Skill> skills) {
            this.skills = skills;
        }

        @Override
        public List<Skill> findAll() {
            failIfDown();
            return List.copyOf(skills.values());
        }

        @Override
        public Optional<Skill> findByCode(String code) {
            failIfDown();
            return Optional.ofNullable(skills.get(code));
        }

        private void failIfDown() {
            if (unexpectedError != null) {
                throw unexpectedError;
            }
            if (down) {
                throw new SkillCatalogUnavailableException("Référentiel down (test)", null);
            }
        }
    }
}