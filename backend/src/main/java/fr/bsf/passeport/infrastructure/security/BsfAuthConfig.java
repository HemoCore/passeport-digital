package fr.bsf.passeport.infrastructure.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import fr.bsf.passeport.domain.model.LoginSettings;
import fr.bsf.passeport.domain.port.LoginProvider;
import fr.bsf.passeport.infrastructure.security.testtokens.TestTokenGenerator;

/** Login with bsf-auth, or with the test token generator in development: one key is trusted, never both. */
@Configuration
public class BsfAuthConfig {

    public static final String SCOPE = "openid profile email";

    @Bean
    JwtDecoder jwtDecoder(AuthProperties properties, ObjectProvider<TestTokenGenerator> testTokens) {
        TestTokenGenerator generator = testTokens.getIfAvailable();
        if (generator != null) {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(generator.publicKey())
                    .signatureAlgorithm(SignatureAlgorithm.RS256)
                    .build();
            decoder.setJwtValidator(AccessTokenValidators.forIssuer(TestTokenGenerator.ISSUER));
            return decoder;
        }
        // The key is chosen by kid, kept in cache, and read again when a token carries an unknown kid
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwksUri().toString())
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(AccessTokenValidators.forIssuer(properties.issuer()));
        return decoder;
    }

    @Bean
    LoginProvider loginProvider(AuthProperties properties, ObjectProvider<TestTokenGenerator> testTokens) {
        // The generator's addresses are relative: the front-end reaches them through its /api/ proxy
        String base = testTokens.getIfAvailable() != null ? TestTokenGenerator.BASE_PATH : properties.issuer();
        LoginSettings settings = new LoginSettings(base + "/oauth2/authorize", base + "/oauth2/token",
                base + "/connect/logout", properties.clientId(), SCOPE);
        return () -> settings;
    }
}
