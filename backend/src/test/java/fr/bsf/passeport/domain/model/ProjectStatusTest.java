package fr.bsf.passeport.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ProjectStatusTest {

    @ParameterizedTest
    @CsvSource({
            "CADRE,           false",
            "EQUIPE_AFFECTEE, false",
            "EN_COURS,        true",
            "TERMINE,         true",
            "CAPITALISE,      true",
            "ABANDONNE,       false",
            "UNKNOWN,         false"
    })
    void proofs_areAcceptedOnlyOnStartedProjectsThatWereNotAbandoned(ProjectStatus status, boolean expected) {
        assertThat(status.acceptsProofs()).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"SUSPENDU", "en_cours", "UNKNOWN"})
    void unknownCode_isKeptAsUnknownInsteadOfFailing(String code) {
        assertThat(ProjectStatus.fromCode(code)).isEqualTo(ProjectStatus.UNKNOWN);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CADRE", "EQUIPE_AFFECTEE", "EN_COURS", "TERMINE", "CAPITALISE", "ABANDONNE"})
    void knownCode_isReadAsIs(String code) {
        assertThat(ProjectStatus.fromCode(code).name()).isEqualTo(code);
    }
}
