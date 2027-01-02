package fr.bsf.passeport.domain.port;

import fr.bsf.passeport.domain.model.Deliverable;
import fr.bsf.passeport.domain.model.ExpectedSkill;
import fr.bsf.passeport.domain.model.Project;
import fr.bsf.passeport.domain.model.TeamMember;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectCatalog {

    List<Project> findProjectsOfMember(UUID memberId);

    Optional<Project> findProject(UUID projectId);

    List<TeamMember> findTeam(UUID projectId);

    List<ExpectedSkill> findExpectedSkills(UUID projectId);

    List<Deliverable> findValidatedDeliverables(UUID projectId);
}
