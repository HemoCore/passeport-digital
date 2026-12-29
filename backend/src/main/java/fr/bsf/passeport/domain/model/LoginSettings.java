package fr.bsf.passeport.domain.model;

/** What the front-end needs to sign in and out with OIDC. Nothing secret. */
public record LoginSettings(String authorizationUrl, String tokenUrl, String logoutUrl, String clientId,
                            String scope) {
}
