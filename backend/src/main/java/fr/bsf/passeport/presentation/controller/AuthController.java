package fr.bsf.passeport.presentation.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.bsf.passeport.application.usecase.GetLoginSettingsUseCase;
import fr.bsf.passeport.domain.model.CurrentUser;
import fr.bsf.passeport.presentation.dto.CurrentUserResponse;
import fr.bsf.passeport.presentation.dto.LoginSettingsResponse;

@RestController
@RequestMapping("/api/v1")
public class AuthController {

    private final GetLoginSettingsUseCase getLoginSettings;

    public AuthController(GetLoginSettingsUseCase getLoginSettings) {
        this.getLoginSettings = getLoginSettings;
    }

    @GetMapping("/auth/config")
    public LoginSettingsResponse loginSettings() {
        return LoginSettingsResponse.from(getLoginSettings.execute());
    }

    @GetMapping("/me")
    public CurrentUserResponse me(@AuthenticationPrincipal CurrentUser user) {
        return CurrentUserResponse.from(user);
    }
}
