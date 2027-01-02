package fr.bsf.passeport.domain.model;

import java.util.EnumSet;
import java.util.Set;

public enum ProjectStatus {
    CADRE, EQUIPE_AFFECTEE, EN_COURS, TERMINE, CAPITALISE, ABANDONNE,
    UNKNOWN;

    private static final Set<ProjectStatus> OPEN_TO_PROOFS = EnumSet.of(EN_COURS, TERMINE, CAPITALISE);

    public boolean acceptsProofs() {
        return OPEN_TO_PROOFS.contains(this);
    }

    public static ProjectStatus fromCode(String code) {
        for (ProjectStatus status : values()) {
            if (status != UNKNOWN && status.name().equals(code)) {
                return status;
            }
        }
        return UNKNOWN;
    }
}
