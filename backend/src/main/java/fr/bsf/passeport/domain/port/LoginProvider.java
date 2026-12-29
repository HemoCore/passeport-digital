package fr.bsf.passeport.domain.port;

import fr.bsf.passeport.domain.model.LoginSettings;

/** Where users sign in: bsf-auth, or the test token generator in development. */
public interface LoginProvider {

    LoginSettings settings();
}
