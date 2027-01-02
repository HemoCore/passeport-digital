package fr.bsf.passeport.infrastructure.client.auth;

import fr.bsf.passeport.domain.model.ProgramContact;
import fr.bsf.passeport.domain.model.Role;
import fr.bsf.passeport.domain.model.UserProfile;
import fr.bsf.passeport.domain.model.UserSummary;
import fr.bsf.passeport.domain.port.ExternalResourceNotFoundException;
import fr.bsf.passeport.domain.port.ExternalService;
import fr.bsf.passeport.domain.port.ExternalServiceUnavailableException;
import fr.bsf.passeport.domain.port.UserDirectory;
import fr.bsf.passeport.infrastructure.client.ExternalApiCall;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class BsfAuthUserDirectory implements UserDirectory {

    private static final Logger log = LoggerFactory.getLogger(BsfAuthUserDirectory.class);

    static final int PAGE_SIZE = 100;
    private static final int MAX_PAGES = 50;
    private static final ExternalService SERVICE = ExternalService.BSF_AUTH;

    private final RestClient restClient;

    public BsfAuthUserDirectory(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public Optional<UserProfile> findUser(UUID userId) {
        Objects.requireNonNull(userId, "userId is required");
        try {
            UserProfileResponse response = call("user " + userId, () -> restClient.get()
                    .uri("/api/v1/users/{id}", userId)
                    .retrieve()
                    .body(UserProfileResponse.class));
            return Optional.ofNullable(response).flatMap(BsfAuthUserDirectory::toProfile);
        } catch (ExternalResourceNotFoundException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<UserSummary> findActiveTutor(UUID apprenticeId) {
        Objects.requireNonNull(apprenticeId, "apprenticeId is required");
        UserSummaryResponse response = call("tutor of " + apprenticeId, () -> restClient.get()
                .uri("/api/v1/users/{id}/tutor", apprenticeId)
                .retrieve()
                .body(UserSummaryResponse.class));
        return Optional.ofNullable(response).flatMap(BsfAuthUserDirectory::toSummary);
    }

    @Override
    public List<UserSummary> findApprenticesOfTutor(UUID tutorId) {
        Objects.requireNonNull(tutorId, "tutorId is required");
        List<TutorshipResponse> tutorships = call("apprentices of tutor " + tutorId, () -> restClient.get()
                .uri("/api/v1/users/{id}/apprentices", tutorId)
                .retrieve()
                .body(new ParameterizedTypeReference<List<TutorshipResponse>>() {
                }));
        if (tutorships == null) {
            return List.of();
        }
        return tutorships.stream()
                .map(TutorshipResponse::apprentice)
                .filter(Objects::nonNull)
                .map(BsfAuthUserDirectory::toSummary)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public List<UserProfile> findApprenticesOfProgram(String programCode) {
        Objects.requireNonNull(programCode, "programCode is required");
        List<UserProfile> apprentices = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            int current = page;
            UserProfilePageResponse response = call("apprentices of program " + programCode + ", page " + current,
                    () -> restClient.get()
                            .uri("/api/v1/users?role=ALTERNANT&programCode={programCode}&page={page}&size={size}",
                                    programCode, current, PAGE_SIZE)
                            .retrieve()
                            .body(UserProfilePageResponse.class));
            if (response == null || response.content() == null) {
                throw new ExternalServiceUnavailableException(SERVICE,
                        "Empty answer from bsf-auth (apprentices of program " + programCode + ")", null);
            }
            response.content().stream().map(BsfAuthUserDirectory::toProfile).flatMap(Optional::stream)
                    .forEach(apprentices::add);
            if (current >= response.totalPages() - 1) {
                return List.copyOf(apprentices);
            }
        }
        log.warn("Apprentices of program {} cut after {} pages", programCode, MAX_PAGES);
        return List.copyOf(apprentices);
    }

    @Override
    public List<ProgramContact> findProgramContacts(String programCode) {
        Objects.requireNonNull(programCode, "programCode is required");
        List<ProgramContactResponse> contacts = call("referents of program " + programCode, () -> restClient.get()
                .uri("/api/v1/programs/{programCode}/referents", programCode)
                .retrieve()
                .body(new ParameterizedTypeReference<List<ProgramContactResponse>>() {
                }));
        if (contacts == null) {
            return List.of();
        }
        return contacts.stream()
                .filter(contact -> contact.id() != null)
                .map(contact -> new ProgramContact(contact.id(), contact.lastName(), contact.firstName(),
                        contact.email(), rolesOf(contact.roles())))
                .toList();
    }

    private <T> T call(String description, Supplier<T> request) {
        return ExternalApiCall.call(SERVICE, description, request);
    }

    private static Optional<UserSummary> toSummary(UserSummaryResponse dto) {
        if (dto.id() == null) {
            return Optional.empty();
        }
        return Optional.of(new UserSummary(dto.id(), dto.lastName(), dto.firstName(), dto.email()));
    }

    private static Optional<UserProfile> toProfile(UserProfileResponse dto) {
        if (dto.id() == null) {
            return Optional.empty();
        }
        return Optional.of(new UserProfile(dto.id(), dto.lastName(), dto.firstName(), dto.email(),
                Boolean.TRUE.equals(dto.active()), dto.programCode(), dto.cohort()));
    }

    private static Set<Role> rolesOf(List<String> codes) {
        if (codes == null) {
            return Set.of();
        }
        return codes.stream()
                .map(Role::fromCode)
                .flatMap(Optional::stream)
                .collect(Collectors.toUnmodifiableSet());
    }
}
