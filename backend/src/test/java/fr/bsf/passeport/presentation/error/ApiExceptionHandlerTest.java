package fr.bsf.passeport.presentation.error;

import fr.bsf.passeport.domain.port.ExternalAccessDeniedException;
import fr.bsf.passeport.domain.port.ExternalAuthenticationException;
import fr.bsf.passeport.domain.port.ExternalResourceNotFoundException;
import fr.bsf.passeport.domain.port.ExternalService;
import fr.bsf.passeport.domain.port.ExternalServiceException;
import fr.bsf.passeport.domain.port.ExternalServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/passport");

    @Test
    void unavailablePortail_gives503_withAClearMessage() {
        ApiError error = handle(new ExternalServiceUnavailableException(ExternalService.PORTAIL, "timeout", null));

        assertThat(error.status()).isEqualTo(503);
        assertThat(error.code()).isEqualTo("EXTERNAL_SERVICE_UNAVAILABLE");
        assertThat(error.message()).isEqualTo("Le Portail ne répond pas pour le moment. Réessayez dans quelques instants.");
        assertThat(error.path()).isEqualTo("/api/v1/passport");
    }

    @Test
    void unavailableBsfAuth_namesTheSignInService() {
        ApiError error = handle(new ExternalServiceUnavailableException(ExternalService.BSF_AUTH, "down", null));

        assertThat(error.status()).isEqualTo(503);
        assertThat(error.message()).startsWith("Le service de connexion ne répond pas");
    }

    @Test
    void refusedTokenOrDeniedAccessOrMissingResource_keepTheirMeaning_withoutTechnicalDetail() {
        assertThat(handle(new ExternalAuthenticationException(ExternalService.PORTAIL, "401 from Portail", null)))
                .extracting(ApiError::status, ApiError::code, ApiError::message)
                .containsExactly(401, "UNAUTHENTICATED", "Vous devez vous connecter.");
        assertThat(handle(new ExternalAccessDeniedException(ExternalService.BSF_AUTH, "403 from bsf-auth", null)))
                .extracting(ApiError::status, ApiError::code)
                .containsExactly(403, "ACCESS_DENIED");
        assertThat(handle(new ExternalResourceNotFoundException(ExternalService.PORTAIL, "404 from Portail", null)))
                .extracting(ApiError::status, ApiError::code)
                .containsExactly(404, "RESOURCE_NOT_FOUND");
    }

    private ApiError handle(ExternalServiceException ex) {
        ResponseEntity<ApiError> response = handler.handleExternalService(ex, request);
        assertThat(response.getStatusCode().value()).isEqualTo(response.getBody().status());
        return response.getBody();
    }
}
