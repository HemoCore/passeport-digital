package fr.bsf.passeport.infrastructure.security.testtokens;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jwt.SignedJWT;

import fr.bsf.passeport.infrastructure.security.AuthProperties;

/** Issues tokens with the same claims as bsf-auth, for fictitious users. */
@Component
@ConditionalOnTestTokens
public class TestTokenGenerator {

    // Never the issuer of bsf-auth: these tokens cannot be mistaken for real ones
    public static final String ISSUER = "http://passeport.test/dev-auth";
    public static final String BASE_PATH = "/api/dev-auth";

    private static final Logger log = LoggerFactory.getLogger(TestTokenGenerator.class);

    // Only in memory, renewed at each start
    private final KeyPair keys = newKeyPair();
    private final String keyId = UUID.randomUUID().toString();
    private final JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(
            new RSAKey.Builder((RSAPublicKey) keys.getPublic()).privateKey(keys.getPrivate()).keyID(keyId).build())));
    private final String clientId;
    private final Duration lifetime;

    public TestTokenGenerator(AuthProperties properties) {
        this.clientId = properties.clientId();
        this.lifetime = properties.testTokens().lifetime();
        log.warn("Test token generator enabled: anyone can sign in with any role. Development only.");
    }

    public RSAPublicKey publicKey() {
        return (RSAPublicKey) keys.getPublic();
    }

    Duration lifetime() {
        return lifetime;
    }

    String accessToken(TestUser user) {
        return sign(claims(user).claim("scope", "openid profile email").id(UUID.randomUUID().toString()));
    }

    String idToken(TestUser user) {
        return sign(claims(user).claim("given_name", user.firstName()).claim("family_name", user.lastName()));
    }

    boolean hasSigned(String token) {
        try {
            return SignedJWT.parse(token).verify(new RSASSAVerifier(publicKey()));
        } catch (ParseException | JOSEException ex) {
            return false;
        }
    }

    private JwtClaimsSet.Builder claims(TestUser user) {
        Instant now = Instant.now();
        return JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(user.id().toString())
                .audience(List.of(clientId))
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .claim("email", user.email())
                .claim("roles", user.roleCodes());
    }

    private String sign(JwtClaimsSet.Builder claims) {
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(keyId).type("JWT").build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }

    private static KeyPair newKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
