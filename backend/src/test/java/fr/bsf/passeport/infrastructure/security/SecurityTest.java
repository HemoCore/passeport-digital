package fr.bsf.passeport.infrastructure.security;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Date;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.SignedJWT;

import fr.bsf.passeport.application.usecase.GetLoginSettingsUseCase;
import fr.bsf.passeport.presentation.controller.AuthController;

/** Real tokens, really verified: the public key is read over HTTP like the one of bsf-auth. */
@WebMvcTest({AuthController.class, SpaceProbeController.class})
@Import({SecurityConfig.class, BsfAuthConfig.class, SpaceProbeController.class, GetLoginSettingsUseCase.class})
class SecurityTest {

    private static final FakeBsfAuth BSF_AUTH = new FakeBsfAuth();

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void bsfAuth(DynamicPropertyRegistry registry) {
        registry.add("passeport.auth.issuer", BSF_AUTH::issuer);
    }

    @Test
    void loginSettings_arePublic_andPointToBsfAuth() throws Exception {
        mvc.perform(get("/api/v1/auth/config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.authorizationUrl").value(BSF_AUTH.issuer() + "/oauth2/authorize"))
                .andExpect(jsonPath("$.tokenUrl").value(BSF_AUTH.issuer() + "/oauth2/token"))
                .andExpect(jsonPath("$.logoutUrl").value(BSF_AUTH.issuer() + "/connect/logout"))
                .andExpect(jsonPath("$.clientId").value("passeport-dev"));
    }

    @Test
    void validToken_givesIdentifierEmailAndRoles_whateverItsAudience() throws Exception {
        String token = FakeBsfAuth.sign(BSF_AUTH.claims("RESPONSABLE_PEDAGOGIQUE", "PORTEUR")
                .audience("portail-dev").build(), BSF_AUTH.key());

        call("/api/v1/me", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(FakeBsfAuth.USER_ID))
                .andExpect(jsonPath("$.email").value("alice.martin@exemple.test"))
                .andExpect(jsonPath("$.roles", contains("RESPONSABLE_PEDAGOGIQUE", "PORTEUR")))
                .andExpect(jsonPath("$.space").value("VALIDATOR"));
    }

    @Test
    void unknownKid_readsThePublicKeyAgain_andRefusesTheOldOne() throws Exception {
        String oldToken = BSF_AUTH.token("ALTERNANT");
        call("/api/v1/me", oldToken).andExpect(status().isOk());

        BSF_AUTH.rotateKey("key-after-restart");

        call("/api/v1/me", BSF_AUTH.token("ALTERNANT")).andExpect(status().isOk());
        call("/api/v1/me", oldToken).andExpect(status().isUnauthorized());
    }

    @Test
    void missingToken_isRefused_inTheCommonErrorFormat() throws Exception {
        mvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("Vous devez vous connecter."))
                .andExpect(jsonPath("$.path").value("/api/v1/me"));
    }

    @ParameterizedTest
    @MethodSource
    void invalidToken_isRefused(String token) throws Exception {
        call("/api/v1/me", token).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    static Stream<Arguments> invalidToken_isRefused() throws JOSEException {
        Date past = Date.from(Instant.now().minusSeconds(600));
        // Classic attack: the public key, known to all, used as an HMAC secret
        SignedJWT hmac = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256)
                .keyID(BSF_AUTH.key().getKeyID()).build(), BSF_AUTH.claims("ALTERNANT").build());
        hmac.sign(new MACSigner(BSF_AUTH.key().toRSAPublicKey().getEncoded()));

        return Stream.of(
                argumentSet("expired", FakeBsfAuth.sign(
                        BSF_AUTH.claims("ALTERNANT").issueTime(past).expirationTime(past).build(), BSF_AUTH.key())),
                argumentSet("without expiration", FakeBsfAuth.sign(
                        BSF_AUTH.claims("ALTERNANT").expirationTime(null).build(), BSF_AUTH.key())),
                argumentSet("other issuer", FakeBsfAuth.sign(
                        BSF_AUTH.claims("ALTERNANT").issuer("http://localhost:9999").build(), BSF_AUTH.key())),
                argumentSet("other key under the same kid", FakeBsfAuth.sign(
                        BSF_AUTH.claims("ALTERNANT").build(), FakeBsfAuth.newKey(BSF_AUTH.key().getKeyID()))),
                argumentSet("other algorithm than RS256", hmac.serialize()));
    }

    @Test
    void tokenInTheUrl_isIgnored() throws Exception {
        mvc.perform(get("/api/v1/me").queryParam("access_token", BSF_AUTH.token("ALTERNANT")))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({
            "ALTERNANT,               200, 403",
            "TUTEUR,                  403, 200",
            "REFERENT_M2I,            403, 200",
            "REFERENT_MAALSI,         403, 200",
            "RESPONSABLE_PEDAGOGIQUE, 403, 200",
            "ADMINISTRATEUR,          403, 403",
            "PORTEUR,                 403, 403",
            "EXPERT,                  403, 403",
            "UNKNOWN_ROLE,            403, 403",
            // Inconsistent token: an apprentice must never reach the validation
            "TUTEUR;ALTERNANT,        200, 403"
    })
    void eachRole_opensOnlyItsOwnSpace(String roles, int apprenticeStatus, int validatorStatus) throws Exception {
        String token = BSF_AUTH.token(roles.split(";"));
        call("/api/v1/me", token).andExpect(status().isOk());
        call("/api/v1/apprentice/probe", token).andExpect(status().is(apprenticeStatus));
        call("/api/v1/validator/probe", token).andExpect(status().is(validatorStatus));
        call("/api/v1/probe/apprentice", token).andExpect(status().is(apprenticeStatus));
        call("/api/v1/probe/validator", token).andExpect(status().is(validatorStatus));
        // Route without its own rule: closed to the roles that have no access to the Passeport
        call("/api/v1/probe/common", token)
                .andExpect(status().is(Math.min(apprenticeStatus, validatorStatus)));
    }

    private ResultActions call(String path, String token) throws Exception {
        return mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }
}
