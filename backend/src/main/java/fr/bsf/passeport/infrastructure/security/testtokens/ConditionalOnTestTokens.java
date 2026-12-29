package fr.bsf.passeport.infrastructure.security.testtokens;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;

/** Two locks: the dev profile (without recette or prod next to it) and an explicit setting. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Profile("dev & !recette & !prod")
@ConditionalOnProperty(name = "passeport.auth.test-tokens.enabled", havingValue = "true")
public @interface ConditionalOnTestTokens {
}
