package fr.bsf.passeport.domain.port;

import fr.bsf.passeport.domain.model.ProgramContact;
import fr.bsf.passeport.domain.model.UserProfile;
import fr.bsf.passeport.domain.model.UserSummary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserDirectory {

    Optional<UserProfile> findUser(UUID userId);

    Optional<UserSummary> findActiveTutor(UUID apprenticeId);

    List<UserSummary> findApprenticesOfTutor(UUID tutorId);

    List<UserProfile> findApprenticesOfProgram(String programCode);

    List<ProgramContact> findProgramContacts(String programCode);
}
