package fr.bsf.passeport.infrastructure.security.testtokens;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/** Opens the generator's own routes, only when it is enabled. */
@Configuration
@ConditionalOnTestTokens
class TestTokensSecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain testTokensSecurity(HttpSecurity http) {
        return http
                .securityMatcher(TestTokenGenerator.BASE_PATH + "/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .build();
    }
}
