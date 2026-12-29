package fr.bsf.passeport.infrastructure.security.testtokens;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import fr.bsf.passeport.infrastructure.security.AuthProperties;

/** Stands in for bsf-auth: same login flow, with a list of test users instead of a password. */
@RestController
@ConditionalOnTestTokens
@RequestMapping(TestTokenGenerator.BASE_PATH)
public class TestTokensController {

    private static final Pattern LOCAL_CALLBACK = Pattern.compile("http://localhost(:\\d+)?/callback");
    private static final Pattern LOCAL_HOME = Pattern.compile("http://localhost(:\\d+)?/");
    private static final int CODE_LIFETIME_SECONDS = 60;

    private record PendingCode(TestUser user, String redirectUri, String codeChallenge, Instant expiresAt) {
    }

    private final Map<String, PendingCode> codes = new ConcurrentHashMap<>();
    private final TestTokenGenerator generator;
    private final String clientId;

    public TestTokensController(TestTokenGenerator generator, AuthProperties properties) {
        this.generator = generator;
        this.clientId = properties.clientId();
    }

    /** Without {@code user}: the page to choose one. With it: back to the front-end with a code. */
    @GetMapping("/oauth2/authorize")
    public ResponseEntity<String> authorize(@RequestParam("response_type") String responseType,
            @RequestParam("client_id") String client, @RequestParam("redirect_uri") String redirectUri,
            @RequestParam String state, @RequestParam("code_challenge") String codeChallenge,
            @RequestParam("code_challenge_method") String challengeMethod,
            @RequestParam(required = false) String user) {
        if (!"code".equals(responseType) || !clientId.equals(client) || !"S256".equals(challengeMethod)
                || !LOCAL_CALLBACK.matcher(redirectUri).matches()) {
            return ResponseEntity.badRequest().contentType(MediaType.TEXT_PLAIN).body("invalid_request");
        }
        TestUser chosen = TestUser.named(user).orElse(null);
        if (chosen == null) {
            return ResponseEntity.ok().contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                    .cacheControl(CacheControl.noStore())
                    .body(userListPage(redirectUri, state, codeChallenge));
        }
        codes.values().removeIf(pending -> pending.expiresAt().isBefore(Instant.now()));
        String code = UUID.randomUUID().toString();
        codes.put(code, new PendingCode(chosen, redirectUri, codeChallenge,
                Instant.now().plusSeconds(CODE_LIFETIME_SECONDS)));
        URI callback = UriComponentsBuilder.fromUriString(redirectUri)
                .queryParam("code", "{code}").queryParam("state", "{state}")
                .encode().buildAndExpand(code, state).toUri();
        return ResponseEntity.status(HttpStatus.FOUND).location(callback).build();
    }

    @PostMapping(path = "/oauth2/token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Map<String, Object>> token(@RequestParam("grant_type") String grantType,
            @RequestParam String code, @RequestParam("redirect_uri") String redirectUri,
            @RequestParam("client_id") String client, @RequestParam("code_verifier") String codeVerifier) {
        PendingCode pending = codes.remove(code);
        boolean valid = "authorization_code".equals(grantType) && clientId.equals(client) && pending != null
                && pending.expiresAt().isAfter(Instant.now()) && pending.redirectUri().equals(redirectUri)
                && pending.codeChallenge().equals(sha256(codeVerifier));
        if (!valid) {
            return ResponseEntity.badRequest().body(Map.of("error", "invalid_grant"));
        }
        return tokensOf(pending.user());
    }

    // No session to close here: the list of users is shown at each login
    @GetMapping("/connect/logout")
    public ResponseEntity<String> logout(@RequestParam("id_token_hint") String idToken,
            @RequestParam("post_logout_redirect_uri") String returnUri) {
        if (!generator.hasSigned(idToken) || !LOCAL_HOME.matcher(returnUri).matches()) {
            return ResponseEntity.badRequest().contentType(MediaType.TEXT_PLAIN).body("invalid_request");
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(returnUri)).build();
    }

    /** Shortcut for curl or Postman: the tokens of a user, without the login flow. */
    @PostMapping("/tokens")
    public ResponseEntity<Map<String, Object>> tokens(@RequestParam String user) {
        return TestUser.named(user).map(this::tokensOf)
                .orElseGet(() -> ResponseEntity.badRequest().body(Map.of("error", "unknown_user")));
    }

    private ResponseEntity<Map<String, Object>> tokensOf(TestUser user) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of(
                "access_token", generator.accessToken(user),
                "id_token", generator.idToken(user),
                "token_type", "Bearer",
                "expires_in", generator.lifetime().toSeconds(),
                "scope", "openid profile email"));
    }

    private String userListPage(String redirectUri, String state, String codeChallenge) {
        StringBuilder items = new StringBuilder();
        for (TestUser user : TestUser.values()) {
            String link = UriComponentsBuilder.fromPath(TestTokenGenerator.BASE_PATH + "/oauth2/authorize")
                    .queryParam("response_type", "code").queryParam("client_id", "{client}")
                    .queryParam("redirect_uri", "{redirect}").queryParam("state", "{state}")
                    .queryParam("code_challenge", "{challenge}").queryParam("code_challenge_method", "S256")
                    .queryParam("user", user.name())
                    .encode().buildAndExpand(clientId, redirectUri, state, codeChallenge).toUriString();
            items.append("<li><a href=\"%s\"><strong>%s %s</strong><span>%s</span></a></li>".formatted(
                    HtmlUtils.htmlEscape(link), user.firstName(), user.lastName(),
                    String.join(", ", user.roleCodes())));
        }
        return """
                <!doctype html>
                <html lang="fr">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Connexion de test</title>
                <style>
                body { margin: 0; padding: 48px 16px; background: #F2F7F5; color: #173333; font: 16px system-ui, sans-serif; }
                main { max-width: 480px; margin: 0 auto; padding: 32px; background: #fff; border: 1px solid #E3E8E6; border-radius: 12px; }
                h1 { margin: 0 0 8px; font-size: 24px; color: #063B3B; }
                p { margin: 0 0 24px; color: #5B625E; }
                ul { margin: 0; padding: 0; list-style: none; }
                a { display: flex; flex-direction: column; gap: 4px; padding: 12px; border-radius: 8px; color: inherit; text-decoration: none; }
                a:hover, a:focus-visible { background: #E5F0E9; }
                span { font-size: 14px; color: #5B625E; }
                </style>
                </head>
                <body>
                <main>
                <h1>Connexion de test</h1>
                <p>Développement uniquement. Choisissez un utilisateur fictif.</p>
                <ul>%s</ul>
                </main>
                </body>
                </html>
                """.replace("%s", items);
    }

    private static String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
