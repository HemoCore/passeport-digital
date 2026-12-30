package fr.bsf.passeport.application.service;

import fr.bsf.passeport.domain.model.SkillLabel;
import fr.bsf.passeport.domain.port.SkillCatalog;
import fr.bsf.passeport.domain.port.SkillCatalogUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Every skill sent to the front goes through here: never throws, so that a skill never breaks a screen. */
@Service
public class SkillLabelResolver {

    private static final Logger log = LoggerFactory.getLogger(SkillLabelResolver.class);

    private final SkillCatalog skillCatalog;

    public SkillLabelResolver(SkillCatalog skillCatalog) {
        this.skillCatalog = skillCatalog;
    }

    public SkillLabel resolve(String code) {
        Objects.requireNonNull(code, "code is required");
        String upperCaseCode = code.strip().toUpperCase(Locale.ROOT);
        try {
            return skillCatalog.findByCode(upperCaseCode)
                    .map(SkillLabel::of)
                    .orElseGet(() -> SkillLabel.codeOnly(upperCaseCode));
        } catch (SkillCatalogUnavailableException e) {
            log.warn("Skill {} shown by its code only, Référentiel unavailable: {}", upperCaseCode, e.getMessage());
            return SkillLabel.codeOnly(upperCaseCode);
        } catch (RuntimeException e) {
            // Last resort: an unexpected error (bug, malformed data) must not break the screen either
            log.error("Skill {} shown by its code only, unexpected error", upperCaseCode, e);
            return SkillLabel.codeOnly(upperCaseCode);
        }
    }

    /** Keyed by upper-case code, in the order of the given codes. */
    public Map<String, SkillLabel> resolveAll(Collection<String> codes) {
        Map<String, SkillLabel> labels = new LinkedHashMap<>();
        for (String code : codes) {
            SkillLabel label = resolve(code);
            labels.putIfAbsent(label.code(), label);
        }
        return labels;
    }
}