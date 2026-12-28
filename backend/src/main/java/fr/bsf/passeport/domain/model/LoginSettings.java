package fr.bsf.passeport.domain.model;

/** What the front-end needs to start the OIDC login. Nothing secret. */
public record LoginSettings(String authorizationUrl, String tokenUrl, String clientId, String scope) {
}
