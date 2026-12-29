package fr.bsf.passeport.presentation.dto;

import fr.bsf.passeport.domain.model.LoginSettings;

public record LoginSettingsResponse(String authorizationUrl, String tokenUrl, String logoutUrl, String clientId,
                                    String scope) {

    public static LoginSettingsResponse from(LoginSettings settings) {
        return new LoginSettingsResponse(settings.authorizationUrl(), settings.tokenUrl(), settings.logoutUrl(),
                settings.clientId(), settings.scope());
    }
}
