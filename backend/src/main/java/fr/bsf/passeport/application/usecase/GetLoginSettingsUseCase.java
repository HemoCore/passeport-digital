package fr.bsf.passeport.application.usecase;

import org.springframework.stereotype.Service;

import fr.bsf.passeport.domain.model.LoginSettings;
import fr.bsf.passeport.domain.port.LoginProvider;

@Service
public class GetLoginSettingsUseCase {

    private final LoginProvider loginProvider;

    public GetLoginSettingsUseCase(LoginProvider loginProvider) {
        this.loginProvider = loginProvider;
    }

    public LoginSettings execute() {
        return loginProvider.settings();
    }
}
