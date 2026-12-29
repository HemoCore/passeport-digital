package fr.bsf.passeport.infrastructure.security.testtokens;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import fr.bsf.passeport.infrastructure.security.AuthProperties;

/** The generator lets anyone sign in: it must be impossible to switch on outside development. */
class TestTokensLockTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withBean(AuthProperties.class, () -> new AuthProperties("http://localhost:9000", "passeport-dev",
                    URI.create("http://localhost:9000/.well-known/jwks.json"),
                    new AuthProperties.TestTokens(true, Duration.ofMinutes(30))))
            .withUserConfiguration(TestTokenGenerator.class, TestTokensController.class);

    @ParameterizedTest
    @ValueSource(strings = {"prod", "recette", "dev,prod"})
    void outsideDevelopment_staysOff_evenWhenAskedFor(String profiles) {
        context.withPropertyValues("spring.profiles.active=" + profiles, "passeport.auth.test-tokens.enabled=true")
                .run(running -> assertThat(running).doesNotHaveBean(TestTokenGenerator.class)
                        .doesNotHaveBean(TestTokensController.class));
    }

    @Test
    void inDevelopment_staysOff_untilAskedFor() {
        context.withPropertyValues("spring.profiles.active=dev")
                .run(running -> assertThat(running).doesNotHaveBean(TestTokenGenerator.class));
    }
}
