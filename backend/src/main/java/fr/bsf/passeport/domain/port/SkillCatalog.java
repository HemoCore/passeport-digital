package fr.bsf.passeport.domain.port;

import fr.bsf.passeport.domain.model.Skill;

import java.util.List;
import java.util.Optional;

/** Implemented in the infrastructure: the domain does not know whether skills come from the API, a cache or a mock. */
public interface SkillCatalog {

    /** Every skill, whatever its status: none is ever left out, even with an unknown status. */
    List<Skill> findAll();

    /** Case-insensitive code; empty if the Référentiel does not know it. */
    Optional<Skill> findByCode(String code);
}
