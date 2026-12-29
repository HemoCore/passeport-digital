package fr.bsf.passeport.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CurrentUserTest {

    @ParameterizedTest
    @CsvSource({
            "REFERENT_M2I,            M2I,    true",
            "REFERENT_M2I,            MAALSI, false",
            "REFERENT_MAALSI,         MAALSI, true",
            "REFERENT_MAALSI,         M2I,    false",
            // Program not known (profile without a program)
            "REFERENT_M2I,            ,       false",
            "RESPONSABLE_PEDAGOGIQUE, M2I,    false"
    })
    void referent_isInChargeOfTheirOwnProgramOnly(Role role, String programCode, boolean expected) {
        CurrentUser user = new CurrentUser(UUID.randomUUID(), "referent@exemple.test", Set.of(role));

        assertThat(user.isReferentOf(programCode)).isEqualTo(expected);
    }
}
