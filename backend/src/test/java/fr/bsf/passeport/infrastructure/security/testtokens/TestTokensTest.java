package fr.bsf.passeport.infrastructure.security.testtokens;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.util.UriComponentsBuilder;

import com.jayway.jsonpath.JsonPath;

import fr.bsf.passeport.application.usecase.GetLoginSettingsUseCase;
import fr.bsf.passeport.infrastructure.security.BsfAuthConfig;
import fr.bsf.passeport.infrastructure.security.SecurityConfig;
import fr.bsf.passeport.presentation.controller.AuthController;

@WebMvcTest({AuthController.class, TestTokensController.class})
@Import({SecurityConfig.class, BsfAuthConfig.class, TestTokensSecurityConfig.class, TestTokenGenerator.class,
        GetLoginSettingsUseCase.class})
@ActiveProfiles("dev")
@TestPropertySource(properties = "passeport.auth.test-tokens.enabled=true")
class TestTokensTest {

    private static final String CALLBACK = "http://localhost:4201/callback";
    // Example pair of RFC 7636
    private static final String VERIFIER = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
    private static final String CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM";

    @Autowired
    private MockMvc mvc;

    @Test
    void loginSettings_pointToTheGenerator() throws Exception {
        mvc.perform(get("/api/v1/auth/config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.authorizationUrl").value("/api/dev-auth/oauth2/authorize"))
                .andExpect(jsonPath("$.tokenUrl").value("/api/dev-auth/oauth2/token"))
                .andExpect(jsonPath("$.logoutUrl").value("/api/dev-auth/connect/logout"));
    }

    @ParameterizedTest
    @EnumSource
    void everyTestUser_canSignIn(TestUser user) throws Exception {
        String tokens = exchange(codeFor(user), VERIFIER).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String me = mvc.perform(get("/api/v1/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + JsonPath.read(tokens, "$.access_token")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<String>read(me, "$.id")).isEqualTo(user.id().toString());
        assertThat(JsonPath.<List<String>>read(me, "$.roles"))
                .containsExactlyInAnyOrderElementsOf(user.roleCodes());
    }

    @Test
    void undeclaredReturnAddress_isRefused() throws Exception {
        mvc.perform(authorize("http://localhost.pirate.example/callback")
                        .queryParam("state", "s").queryParam("user", "ALICE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void wrongPkceVerifier_isRefused() throws Exception {
        exchange(codeFor(TestUser.ALICE), "x".repeat(43)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    @Test
    void tokenShortcut_worksWithoutTheLoginFlow() throws Exception {
        mvc.perform(post("/api/dev-auth/tokens").param("user", "claire")).andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").exists());
    }

    @Test
    void logout_returnsToTheApplication_onlyWithItsOwnTokenAndAddress() throws Exception {
        String tokens = mvc.perform(post("/api/dev-auth/tokens").param("user", "alice"))
                .andReturn().getResponse().getContentAsString();
        String idToken = JsonPath.read(tokens, "$.id_token");

        mvc.perform(logout(idToken, "http://localhost:4201/")).andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:4201/"));
        mvc.perform(logout("undefined", "http://localhost:4201/")).andExpect(status().isBadRequest());
        mvc.perform(logout(idToken, "http://localhost.pirate.example/")).andExpect(status().isBadRequest());
    }

    private static MockHttpServletRequestBuilder logout(String idToken, String returnUri) {
        return get("/api/dev-auth/connect/logout")
                .queryParam("id_token_hint", idToken).queryParam("post_logout_redirect_uri", returnUri);
    }

    private String codeFor(TestUser user) throws Exception {
        String location = mvc.perform(authorize(CALLBACK).queryParam("state", "abc").queryParam("user", user.name()))
                .andExpect(status().isFound()).andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
        assertThat(location).startsWith(CALLBACK + "?").contains("state=abc");
        return UriComponentsBuilder.fromUri(URI.create(location)).build().getQueryParams().getFirst("code");
    }

    private static MockHttpServletRequestBuilder authorize(String redirectUri) {
        return get("/api/dev-auth/oauth2/authorize")
                .queryParam("response_type", "code").queryParam("client_id", "passeport-dev")
                .queryParam("redirect_uri", redirectUri).queryParam("scope", "openid profile email")
                .queryParam("code_challenge", CHALLENGE).queryParam("code_challenge_method", "S256");
    }

    private ResultActions exchange(String code, String verifier) throws Exception {
        return mvc.perform(post("/api/dev-auth/oauth2/token").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("grant_type", "authorization_code").param("code", code).param("redirect_uri", CALLBACK)
                .param("client_id", "passeport-dev").param("code_verifier", verifier));
    }
}
