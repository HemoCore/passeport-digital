package fr.bsf.passeport.infrastructure.client.portail;

import fr.bsf.passeport.domain.model.Deliverable;
import fr.bsf.passeport.domain.model.ExpectedSkill;
import fr.bsf.passeport.domain.model.Project;
import fr.bsf.passeport.domain.model.ProjectStatus;
import fr.bsf.passeport.domain.model.TeamMember;
import fr.bsf.passeport.domain.port.ExternalAccessDeniedException;
import fr.bsf.passeport.domain.port.ExternalAuthenticationException;
import fr.bsf.passeport.domain.port.ExternalResourceNotFoundException;
import fr.bsf.passeport.domain.port.ExternalService;
import fr.bsf.passeport.domain.port.ExternalServiceUnavailableException;
import fr.bsf.passeport.domain.port.ProjectCatalog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class PortailProjectCatalog implements ProjectCatalog {

    private static final Logger log = LoggerFactory.getLogger(PortailProjectCatalog.class);

    static final int PAGE_SIZE = 100;
    private static final int MAX_PAGES = 50;
    private static final ExternalService SERVICE = ExternalService.PORTAIL;

    private final RestClient restClient;

    public PortailProjectCatalog(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public List<Project> findProjectsOfMember(UUID memberId) {
        Objects.requireNonNull(memberId, "memberId is required");
        List<Project> projects = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            int current = page;
            ProjectPageResponse response = call("projects of member " + memberId + ", page " + current,
                    () -> restClient.get()
                            .uri("/api/v1/projects?memberId={memberId}&page={page}&size={size}",
                                    memberId, current, PAGE_SIZE)
                            .retrieve()
                            .body(ProjectPageResponse.class));
            if (response == null || response.content() == null) {
                throw new ExternalServiceUnavailableException(SERVICE,
                        "Empty answer from the Portail (projects of member " + memberId + ")", null);
            }
            response.content().stream().map(this::toProject).flatMap(Optional::stream).forEach(projects::add);
            if (current >= response.totalPages() - 1) {
                return List.copyOf(projects);
            }
        }
        log.warn("Projects of member {} cut after {} pages", memberId, MAX_PAGES);
        return List.copyOf(projects);
    }

    @Override
    public Optional<Project> findProject(UUID projectId) {
        Objects.requireNonNull(projectId, "projectId is required");
        try {
            ProjectResponse response = call("project " + projectId, () -> restClient.get()
                    .uri("/api/v1/projects/{id}", projectId)
                    .retrieve()
                    .body(ProjectResponse.class));
            return Optional.ofNullable(response).flatMap(this::toProject);
        } catch (ExternalResourceNotFoundException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<TeamMember> findTeam(UUID projectId) {
        List<TeamMemberResponse> members = callList("team of project " + projectId,
                "/api/v1/projects/{id}/team", projectId, new ParameterizedTypeReference<>() {
                });
        return members.stream()
                .filter(member -> member.userId() != null && member.assignedAt() != null)
                .map(member -> new TeamMember(member.userId(), member.projectRole(), member.assignedAt(),
                        member.removedAt()))
                .toList();
    }

    @Override
    public List<ExpectedSkill> findExpectedSkills(UUID projectId) {
        List<ExpectedSkillResponse> skills = callList("expected skills of project " + projectId,
                "/api/v1/projects/{id}/expected-skills", projectId, new ParameterizedTypeReference<>() {
                });
        return skills.stream()
                .filter(skill -> skill.skillCode() != null && !skill.skillCode().isBlank())
                .map(skill -> new ExpectedSkill(skill.skillCode(), skill.proofDetails()))
                .toList();
    }

    @Override
    public List<Deliverable> findValidatedDeliverables(UUID projectId) {
        List<DeliverableResponse> deliverables = callList("validated deliverables of project " + projectId,
                "/api/v1/projects/{id}/deliverables?status=VALIDE", projectId, new ParameterizedTypeReference<>() {
                });
        return deliverables.stream()
                .filter(deliverable -> deliverable.id() != null && "VALIDE".equals(deliverable.status()))
                .map(deliverable -> new Deliverable(deliverable.id(),
                        deliverable.projectId() != null ? deliverable.projectId() : projectId,
                        deliverable.title(), deliverable.url(), deliverable.validatedAt(),
                        deliverable.versionNumber(), contributorIds(deliverable)))
                .toList();
    }

    private <T> List<T> callList(String description, String uri, UUID projectId,
                                 ParameterizedTypeReference<List<T>> type) {
        Objects.requireNonNull(projectId, "projectId is required");
        List<T> items = call(description, () -> restClient.get()
                .uri(uri, projectId)
                .retrieve()
                .body(type));
        return items != null ? items : List.of();
    }

    private <T> T call(String description, Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new ExternalAuthenticationException(SERVICE, "Token refused by the Portail: " + description, e);
        } catch (HttpClientErrorException.Forbidden e) {
            throw new ExternalAccessDeniedException(SERVICE, "Access denied by the Portail: " + description, e);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ExternalResourceNotFoundException(SERVICE, "Not found in the Portail: " + description, e);
        } catch (HttpServerErrorException | ResourceAccessException e) {
            log.error("Portail unavailable ({}): {}", description, e.getMessage());
            throw new ExternalServiceUnavailableException(SERVICE, "Portail unavailable: " + description, e);
        } catch (RestClientException e) {
            log.error("Unexpected answer from the Portail ({}): {}", description, e.getMessage());
            throw new ExternalServiceUnavailableException(SERVICE, "Unexpected answer from the Portail: " + description, e);
        }
    }

    private Optional<Project> toProject(ProjectResponse dto) {
        if (dto.id() == null || dto.title() == null) {
            log.warn("Project without id or title ignored ({})", dto.id());
            return Optional.empty();
        }
        ProjectStatus status = ProjectStatus.fromCode(dto.status());
        if (status == ProjectStatus.UNKNOWN) {
            log.warn("Project {}: status '{}' unknown to the Passeport, kept as UNKNOWN", dto.id(), dto.status());
        }
        return Optional.of(new Project(dto.id(), dto.title(), dto.problem(), dto.objectives(), dto.programCode(),
                status, dto.startDate(), dto.endDate(), Boolean.TRUE.equals(dto.confidential())));
    }

    private static Set<UUID> contributorIds(DeliverableResponse deliverable) {
        if (deliverable.contributors() == null) {
            return Set.of();
        }
        return deliverable.contributors().stream()
                .map(DeliverableResponse.Contributor::userId)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }
}
